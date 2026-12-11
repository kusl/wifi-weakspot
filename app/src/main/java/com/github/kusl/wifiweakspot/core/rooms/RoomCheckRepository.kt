package com.github.kusl.wifiweakspot.core.rooms

import com.github.kusl.wifiweakspot.core.database.dao.WifiWeakspotDao
import com.github.kusl.wifiweakspot.core.log.Logger
import com.github.kusl.wifiweakspot.core.database.entities.toEntity
import com.github.kusl.wifiweakspot.core.database.entities.toRoomReading
import com.github.kusl.wifiweakspot.core.wifi.SignalQuality
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable

/** A few seconds of connected-link readings taken while standing in one room. */
@Serializable
data class RoomReading(
    val id: String,
    val name: String,
    val averageRssi: Int,
    val minRssi: Int,
    val linkSpeedMbps: Int,
    val frequencyMhz: Int,
    val ssid: String,
    val bssid: String,
    val samples: Int,
    val timestamp: Long,
    /** Median router response while saving, when the router answered. */
    val routerMs: Float? = null,
    /** Legacy sender-rate estimate; retained for decoding old data but never displayed as throughput. */
    val speedMbps: Float? = null
) {
    val quality: SignalQuality get() = SignalQuality.of(averageRssi)
}

/** Builds one reading from link samples; returns null when nothing was measured. */
fun summarizeRoom(
    id: String,
    name: String,
    rssiSamples: List<Int>,
    linkSpeedsMbps: List<Int>,
    frequencyMhz: Int,
    ssid: String,
    bssid: String,
    timestamp: Long,
    routerMs: Float? = null
): RoomReading? {
    if (name.trim().isEmpty()) return null
    val valid = rssiSamples.filter { it in -100..-1 }
    if (valid.isEmpty()) return null
    return RoomReading(
        id = id,
        name = name.trim(),
        averageRssi = kotlin.math.round(valid.average()).toInt(),
        minRssi = valid.min(),
        linkSpeedMbps = linkSpeedsMbps.filter { it > 0 }.takeIf { it.isNotEmpty() }?.let { kotlin.math.round(it.average()).toInt() } ?: 0,
        frequencyMhz = frequencyMhz,
        ssid = ssid,
        bssid = bssid,
        samples = valid.size,
        timestamp = timestamp,
        routerMs = routerMs?.takeIf { it.isFinite() && it >= 0f }
    )
}

/** A stable network scope. Unknown SSIDs fall back to the access point, never a global bucket. */
fun roomNetworkKey(ssid: String, bssid: String): String? {
    val name = ssid.trim().removeSurrounding("\"")
    val unknownNames = setOf("<unknown ssid>", "Your Wi-Fi", "Wi-Fi network", "Connected Wi-Fi")
    if (name.isNotBlank() && unknownNames.none { it.equals(name, ignoreCase = true) }) return "ssid:$name"
    return bssid.lowercase().takeIf { it.isNotBlank() && it != "02:00:00:00:00:00" && it != "00:00:00:00:00:00" }?.let { "ap:$it" }
}

val RoomReading.networkKey: String? get() = roomNetworkKey(ssid, bssid)
val RoomReading.spotKey: String get() = "${(networkKey ?: id).length}:${networkKey ?: id}:${name.lowercase()}"

fun List<RoomReading>.forNetwork(ssid: String, bssid: String): List<RoomReading> {
    val key = roomNetworkKey(ssid, bssid) ?: return emptyList()
    return filter { it.networkKey == key }
}

/** Rechecks append; saving an existing ID is idempotent (including Undo). */
fun List<RoomReading>.upsert(reading: RoomReading): List<RoomReading> =
    filterNot { it.id == reading.id } + reading

class RoomCheckRepository(private val dao: WifiWeakspotDao) {
    private val log = Logger("Rooms")

    val readings: Flow<List<RoomReading>> = dao.getAllRoomReadings()
        .map { rows -> rows.map { it.toRoomReading() } }

    suspend fun save(reading: RoomReading) {
        log.i { "Saving reading ${reading.id} for \"${reading.name}\": ${reading.averageRssi} dBm over ${reading.samples} samples" }
        dao.upsertRoomReading(reading.toEntity())
    }

    suspend fun saveAll(readings: List<RoomReading>) {
        log.d { "Saving ${readings.size} readings" }
        dao.upsertRoomReadings(readings.map { it.toEntity() })
    }

    /** Import is additive and retry-safe; a local reading always wins an ID collision. */
    suspend fun importMissing(readings: List<RoomReading>) {
        log.i { "Importing up to ${readings.size} readings" }
        dao.insertMissingRoomReadings(readings.map { it.toEntity() })
    }

    /** Remove the room's whole history in one write, so an older check cannot reappear. */
    suspend fun deleteSpot(spotKey: String) {
        log.i { "Deleting every reading for spot $spotKey" }
        dao.deleteRoomReadingsBySpot(spotKey)
    }

    suspend fun delete(id: String) {
        log.i { "Deleting reading $id" }
        dao.deleteRoomReading(id)
    }

    suspend fun clear() {
        log.w { "Clearing all room readings" }
        dao.clearRoomReadings()
    }
}
