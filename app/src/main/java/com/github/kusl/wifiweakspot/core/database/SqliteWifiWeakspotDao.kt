package com.github.kusl.wifiweakspot.core.database

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.github.kusl.wifiweakspot.core.database.AppDatabase.Companion.LAN_DEVICES
import com.github.kusl.wifiweakspot.core.database.AppDatabase.Companion.RESTORED_ARCHIVES
import com.github.kusl.wifiweakspot.core.database.AppDatabase.Companion.ROOM_READINGS
import com.github.kusl.wifiweakspot.core.database.AppDatabase.Companion.SPEED_TESTS
import com.github.kusl.wifiweakspot.core.database.AppDatabase.Companion.SURVEY_POINTS
import com.github.kusl.wifiweakspot.core.database.AppDatabase.Companion.SURVEY_PROJECTS
import com.github.kusl.wifiweakspot.core.database.AppDatabase.Companion.TOOL_RESULTS
import com.github.kusl.wifiweakspot.core.database.AppDatabase.Companion.WIFI_SCANS
import com.github.kusl.wifiweakspot.core.database.dao.BackupSnapshot
import com.github.kusl.wifiweakspot.core.database.dao.RestoredMap
import com.github.kusl.wifiweakspot.core.database.dao.WifiWeakspotDao
import com.github.kusl.wifiweakspot.core.database.entities.LanDeviceEntity
import com.github.kusl.wifiweakspot.core.database.entities.RoomReadingEntity
import com.github.kusl.wifiweakspot.core.database.entities.SpeedTestResultEntity
import com.github.kusl.wifiweakspot.core.database.entities.SurveyPointEntity
import com.github.kusl.wifiweakspot.core.database.entities.SurveyProjectEntity
import com.github.kusl.wifiweakspot.core.database.entities.ToolResultEntity
import com.github.kusl.wifiweakspot.core.database.entities.WifiScanResultEntity
import com.github.kusl.wifiweakspot.core.log.Logger
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * [WifiWeakspotDao] on Android's SQLite. Every table has a version counter; a write bumps the
 * counters of the tables it touched, and each observed query runs again when one of its counters moves.
 */
class SqliteWifiWeakspotDao(
    private val database: AppDatabase,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : WifiWeakspotDao {
    private val log = Logger("Dao")
    private val versions = listOf(
        WIFI_SCANS, LAN_DEVICES, TOOL_RESULTS, SPEED_TESTS, SURVEY_PROJECTS, SURVEY_POINTS, ROOM_READINGS, RESTORED_ARCHIVES,
    ).associateWith { MutableStateFlow(0L) }

    private fun changed(vararg tables: String) = tables.forEach { table ->
        val version = versions.getValue(table)
        synchronized(version) { version.value += 1 }
    }

    private fun <T> observe(vararg tables: String, query: SQLiteDatabase.() -> T): Flow<T> =
        combine(tables.map(versions::getValue)) { it.sum() }
            .conflate()
            .map { database.readableDatabase.query() }
            .distinctUntilChanged()
            .flowOn(io)

    private suspend fun <T> read(query: SQLiteDatabase.() -> T): T = withContext(io) { database.readableDatabase.query() }

    private suspend fun <T> write(vararg tables: String, block: SQLiteDatabase.() -> T): T = withContext(io) {
        val db = database.writableDatabase
        db.beginTransaction()
        val result = try {
            db.block().also { db.setTransactionSuccessful() }
        } catch (e: Exception) {
            log.e(e) { "Write to ${tables.joinToString()} failed and was rolled back" }
            throw e
        } finally {
            db.endTransaction()
        }
        changed(*tables)
        result
    }

    override suspend fun saveWifiScans(results: List<WifiScanResultEntity>): Unit = write(WIFI_SCANS) {
        results.forEach { insertWithOnConflict(WIFI_SCANS, null, it.values(), SQLiteDatabase.CONFLICT_REPLACE) }
        execSQL("DELETE FROM $WIFI_SCANS WHERE id NOT IN (SELECT id FROM $WIFI_SCANS ORDER BY timestamp DESC, id DESC LIMIT 3000)")
        log.v { "Saved ${results.size} scan results" }
    }

    override fun getRecentWifiScans() = observe(WIFI_SCANS) {
        list("SELECT * FROM $WIFI_SCANS ORDER BY timestamp DESC LIMIT 3000") { wifiScan() }
    }

    override suspend fun saveLanDevices(devices: List<LanDeviceEntity>): Unit = write(LAN_DEVICES) {
        devices.forEach { insertWithOnConflict(LAN_DEVICES, null, it.values(), SQLiteDatabase.CONFLICT_REPLACE) }
        execSQL(
            """DELETE FROM $LAN_DEVICES WHERE rowid IN (
                SELECT rowid FROM $LAN_DEVICES WHERE customName IS NULL AND isTrusted = 0
                ORDER BY lastSeen DESC, rowid DESC LIMIT -1 OFFSET 1000)""",
        )
        log.d { "Saved ${devices.size} LAN devices" }
    }

    override fun countLatestLanDevices(networkKey: String) = observe(LAN_DEVICES) {
        single(
            """SELECT NULLIF(COUNT(*), 0) FROM $LAN_DEVICES WHERE networkKey = ? AND lastSeen >= (
                SELECT MAX(lastSeen) - 120000 FROM $LAN_DEVICES WHERE networkKey = ?)""",
            networkKey, networkKey,
        ) { intOrNull(0) }
    }

    override fun getAllLanDevices() = observe(LAN_DEVICES) {
        list("SELECT * FROM $LAN_DEVICES ORDER BY lastSeen DESC") { lanDevice() }
    }

    override suspend fun getLanDevice(ip: String, networkKey: String) = read {
        single("SELECT * FROM $LAN_DEVICES WHERE ipAddress = ? AND networkKey = ?", ip, networkKey) { lanDevice() }
    }

    override suspend fun renameLanDevice(ip: String, networkKey: String, name: String?): Unit = write(LAN_DEVICES) {
        update(LAN_DEVICES, ContentValues().apply { put("customName", name) }, "ipAddress = ? AND networkKey = ?", arrayOf(ip, networkKey))
        log.i { "Renamed $ip to ${name ?: "(no name)"}" }
    }

    override suspend fun insertToolResult(result: ToolResultEntity): Unit = write(TOOL_RESULTS) {
        insertWithOnConflict(TOOL_RESULTS, null, result.values(), SQLiteDatabase.CONFLICT_REPLACE)
        execSQL("DELETE FROM $TOOL_RESULTS WHERE id IN (SELECT id FROM $TOOL_RESULTS ORDER BY timestamp DESC, id DESC LIMIT -1 OFFSET 1000)")
        log.d { "Saved ${result.toolType} result for ${result.target} (success=${result.isSuccess})" }
    }

    override suspend fun getLatestPortScan(host: String, networkKey: String) = read {
        single(
            "SELECT * FROM $TOOL_RESULTS WHERE target = ? AND networkKey = ? AND toolType = 'PORT_SCAN' AND isSuccess = 1 ORDER BY timestamp DESC LIMIT 1",
            host, networkKey,
        ) { toolResult() }
    }

    override fun getToolHistory() = observe(TOOL_RESULTS) {
        list("SELECT * FROM $TOOL_RESULTS ORDER BY timestamp DESC") { toolResult() }
    }

    override suspend fun insertSpeedTest(result: SpeedTestResultEntity): Long = write(SPEED_TESTS) {
        val id = insertWithOnConflict(SPEED_TESTS, null, result.values(), SQLiteDatabase.CONFLICT_REPLACE)
        execSQL("DELETE FROM $SPEED_TESTS WHERE id IN (SELECT id FROM $SPEED_TESTS ORDER BY timestamp DESC, id DESC LIMIT -1 OFFSET 1000)")
        log.d { "Saved router check $id: ${result.pingMs} ms to ${result.serverName}" }
        id
    }

    override fun countSpeedTests() = observe(SPEED_TESTS) {
        single("SELECT COUNT(*) FROM $SPEED_TESTS") { getInt(0) } ?: 0
    }

    override fun getLatestRouterTest(networkKey: String) = observe(SPEED_TESTS) {
        single(
            "SELECT * FROM $SPEED_TESTS WHERE networkKey = ? AND serverName GLOB 'Router *' ORDER BY timestamp DESC, id DESC LIMIT 1",
            networkKey,
        ) { speedTest() }
    }

    override suspend fun tagSpeedTest(id: Long, room: String?): Unit = write(SPEED_TESTS) {
        update(SPEED_TESTS, ContentValues().apply { put("room", room) }, "id = ?", arrayOf(id.toString()))
    }

    override fun getSpeedTestHistory() = observe(SPEED_TESTS) {
        list("SELECT * FROM $SPEED_TESTS ORDER BY timestamp DESC") { speedTest() }
    }

    override suspend fun clearHistory(): Unit = write(WIFI_SCANS, LAN_DEVICES, TOOL_RESULTS, SPEED_TESTS) {
        listOf(WIFI_SCANS, LAN_DEVICES, TOOL_RESULTS, SPEED_TESTS).forEach { delete(it, null, null) }
        log.w { "History cleared" }
    }

    override fun getAllRoomReadings() = observe(ROOM_READINGS) {
        list("SELECT * FROM $ROOM_READINGS ORDER BY timestamp ASC") { roomReading() }
    }

    override suspend fun snapshotRoomReadings() = read {
        list("SELECT * FROM $ROOM_READINGS ORDER BY timestamp ASC") { roomReading() }
    }

    override suspend fun upsertRoomReading(reading: RoomReadingEntity): Unit = upsertRoomReadings(listOf(reading))

    override suspend fun upsertRoomReadings(readings: List<RoomReadingEntity>): Unit = write(ROOM_READINGS) {
        readings.forEach { insertWithOnConflict(ROOM_READINGS, null, it.values(), SQLiteDatabase.CONFLICT_REPLACE) }
    }

    override suspend fun insertMissingRoomReadings(readings: List<RoomReadingEntity>): Unit = write(ROOM_READINGS) {
        val added = readings.count { insertWithOnConflict(ROOM_READINGS, null, it.values(), SQLiteDatabase.CONFLICT_IGNORE) != -1L }
        log.i { "Added $added of ${readings.size} room readings; the rest were already here" }
    }

    override suspend fun deleteRoomReadingsBySpot(spotKey: String): Unit = write(ROOM_READINGS) {
        delete(ROOM_READINGS, "spotKey = ?", arrayOf(spotKey))
    }

    override suspend fun deleteRoomReading(id: String): Unit = write(ROOM_READINGS) {
        delete(ROOM_READINGS, "id = ?", arrayOf(id))
    }

    override suspend fun clearRoomReadings(): Unit = write(ROOM_READINGS) {
        delete(ROOM_READINGS, null, null)
    }

    override suspend fun insertSurveyProject(project: SurveyProjectEntity): Long = write(SURVEY_PROJECTS) {
        insertOrThrow(SURVEY_PROJECTS, null, project.values()).also { log.i { "Created map $it \"${project.name}\"" } }
    }

    override fun getAllProjects() = observe(SURVEY_PROJECTS) {
        list("SELECT * FROM $SURVEY_PROJECTS ORDER BY updatedAt DESC") { surveyProject() }
    }

    override suspend fun updateSurveyProject(project: SurveyProjectEntity): Unit = write(SURVEY_PROJECTS) {
        update(SURVEY_PROJECTS, project.values(), "id = ?", arrayOf(project.id.toString()))
    }

    override suspend fun markSurveyProjectUsed(projectId: Long, timestamp: Long): Unit = write(SURVEY_PROJECTS) {
        update(SURVEY_PROJECTS, ContentValues().apply { put("updatedAt", timestamp) }, "id = ?", arrayOf(projectId.toString()))
    }

    override suspend fun replaceSurveyTarget(project: SurveyProjectEntity): Unit = write(SURVEY_PROJECTS, SURVEY_POINTS) {
        delete(SURVEY_POINTS, "projectId = ?", arrayOf(project.id.toString()))
        update(SURVEY_PROJECTS, project.values(), "id = ?", arrayOf(project.id.toString()))
        log.i { "Map ${project.id} now measures ${project.targetSsid ?: project.targetBssid ?: "the connected network"}; its points were cleared" }
    }

    override suspend fun deleteSurveyPoint(pointId: Long): Unit = write(SURVEY_POINTS) {
        delete(SURVEY_POINTS, "id = ?", arrayOf(pointId.toString()))
    }

    override suspend fun updateSurveyPoint(point: SurveyPointEntity): Unit = write(SURVEY_POINTS) {
        update(SURVEY_POINTS, point.values(), "id = ?", arrayOf(point.id.toString()))
    }

    override suspend fun insertSurveyPoint(point: SurveyPointEntity): Unit = write(SURVEY_POINTS) {
        insertOrThrow(SURVEY_POINTS, null, point.values())
    }

    override fun getPointsForProject(projectId: Long) = observe(SURVEY_POINTS) {
        list("SELECT * FROM $SURVEY_POINTS WHERE projectId = ?", projectId.toString()) { surveyPoint() }
    }

    override fun getAllPoints() = observe(SURVEY_POINTS) {
        list("SELECT * FROM $SURVEY_POINTS") { surveyPoint() }
    }

    override suspend fun deleteFloorPoints(projectId: Long, floorId: Int): Unit = write(SURVEY_POINTS) {
        delete(SURVEY_POINTS, "projectId = ? AND floorId = ?", arrayOf(projectId.toString(), floorId.toString()))
    }

    override suspend fun deletePointsForProject(projectId: Long): Unit = write(SURVEY_POINTS) {
        delete(SURVEY_POINTS, "projectId = ?", arrayOf(projectId.toString()))
    }

    override suspend fun deleteProject(project: SurveyProjectEntity): Unit = write(SURVEY_PROJECTS, SURVEY_POINTS) {
        delete(SURVEY_PROJECTS, "id = ?", arrayOf(project.id.toString()))
        log.i { "Deleted map ${project.id} \"${project.name}\"" }
    }

    override suspend fun snapshotForBackup(): BackupSnapshot = withContext(io) {
        val db = database.readableDatabase
        db.beginTransactionNonExclusive()
        try {
            BackupSnapshot(
                projects = db.list("SELECT * FROM $SURVEY_PROJECTS ORDER BY updatedAt DESC") { surveyProject() },
                points = db.list("SELECT * FROM $SURVEY_POINTS") { surveyPoint() },
                roomReadings = db.list("SELECT * FROM $ROOM_READINGS ORDER BY timestamp ASC") { roomReading() },
            ).also { db.setTransactionSuccessful() }
        } finally {
            db.endTransaction()
        }
    }

    override suspend fun isArchiveRestored(archiveId: String) = read {
        single("SELECT 1 FROM $RESTORED_ARCHIVES WHERE archiveId = ?", archiveId) { true } ?: false
    }

    override suspend fun restoreArchive(archiveId: String, maps: List<RestoredMap>, readings: List<RoomReadingEntity>): Boolean =
        write(SURVEY_PROJECTS, SURVEY_POINTS, ROOM_READINGS, RESTORED_ARCHIVES) {
            val marker = ContentValues().apply {
                put("archiveId", archiveId)
                put("restoredAt", System.currentTimeMillis())
            }
            if (insertWithOnConflict(RESTORED_ARCHIVES, null, marker, SQLiteDatabase.CONFLICT_IGNORE) == -1L) {
                log.i { "Archive $archiveId was already restored" }
                return@write false
            }
            maps.forEach { (project, points) ->
                val id = insertOrThrow(SURVEY_PROJECTS, null, project.copy(id = 0).values())
                points.forEach { insertOrThrow(SURVEY_POINTS, null, it.copy(id = 0, projectId = id).values()) }
            }
            readings.forEach { insertWithOnConflict(ROOM_READINGS, null, it.values(), SQLiteDatabase.CONFLICT_IGNORE) }
            log.i { "Restored archive $archiveId: ${maps.size} maps, ${maps.sumOf { it.points.size }} points, up to ${readings.size} readings" }
            true
        }
}

private inline fun <T> SQLiteDatabase.list(sql: String, vararg args: String, row: Cursor.() -> T): List<T> =
    rawQuery(sql, args).use { cursor -> buildList(cursor.count) { while (cursor.moveToNext()) add(cursor.row()) } }

private inline fun <T> SQLiteDatabase.single(sql: String, vararg args: String, row: Cursor.() -> T): T? =
    rawQuery(sql, args).use { cursor -> if (cursor.moveToFirst()) cursor.row() else null }

private fun Cursor.col(name: String) = getColumnIndexOrThrow(name)
private fun Cursor.long(name: String) = getLong(col(name))
private fun Cursor.int(name: String) = getInt(col(name))
private fun Cursor.float(name: String) = getFloat(col(name))
private fun Cursor.string(name: String): String = getString(col(name))
private fun Cursor.bool(name: String) = getInt(col(name)) != 0
private fun Cursor.stringOrNull(name: String): String? = col(name).let { if (isNull(it)) null else getString(it) }
private fun Cursor.intOrNull(name: String): Int? = col(name).let { if (isNull(it)) null else getInt(it) }
private fun Cursor.intOrNull(index: Int): Int? = if (isNull(index)) null else getInt(index)
private fun Cursor.floatOrNull(name: String): Float? = col(name).let { if (isNull(it)) null else getFloat(it) }

private fun ContentValues.putId(id: Long) {
    if (id != 0L) put("id", id)
}

private fun Cursor.wifiScan() = WifiScanResultEntity(
    id = long("id"), timestamp = long("timestamp"), ssid = string("ssid"), bssid = string("bssid"), rssi = int("rssi"),
    frequency = int("frequency"), channelWidth = int("channelWidth"), security = string("security"), vendor = stringOrNull("vendor"),
)

private fun WifiScanResultEntity.values() = ContentValues().apply {
    putId(id)
    put("timestamp", timestamp); put("ssid", ssid); put("bssid", bssid); put("rssi", rssi)
    put("frequency", frequency); put("channelWidth", channelWidth); put("security", security); put("vendor", vendor)
}

private fun Cursor.lanDevice() = LanDeviceEntity(
    ipAddress = string("ipAddress"), macAddress = stringOrNull("macAddress"), hostname = stringOrNull("hostname"),
    vendor = stringOrNull("vendor"), lastSeen = long("lastSeen"), isOnline = bool("isOnline"), isTrusted = bool("isTrusted"),
    customName = stringOrNull("customName"), announcedName = stringOrNull("announcedName"), model = stringOrNull("model"),
    services = stringOrNull("services"), networkKey = string("networkKey"),
)

private fun LanDeviceEntity.values() = ContentValues().apply {
    put("ipAddress", ipAddress); put("macAddress", macAddress); put("hostname", hostname); put("vendor", vendor)
    put("lastSeen", lastSeen); put("isOnline", isOnline); put("isTrusted", isTrusted); put("customName", customName)
    put("announcedName", announcedName); put("model", model); put("services", services); put("networkKey", networkKey)
}

private fun Cursor.toolResult() = ToolResultEntity(
    id = long("id"), timestamp = long("timestamp"), toolType = string("toolType"), target = string("target"),
    resultJson = string("resultJson"), isSuccess = bool("isSuccess"), networkKey = stringOrNull("networkKey"),
)

private fun ToolResultEntity.values() = ContentValues().apply {
    putId(id)
    put("timestamp", timestamp); put("toolType", toolType); put("target", target)
    put("resultJson", resultJson); put("isSuccess", isSuccess); put("networkKey", networkKey)
}

private fun Cursor.speedTest() = SpeedTestResultEntity(
    id = long("id"), timestamp = long("timestamp"), downloadMbps = float("downloadMbps"), uploadMbps = float("uploadMbps"),
    pingMs = float("pingMs"), jitterMs = float("jitterMs"), serverName = string("serverName"), rssi = intOrNull("rssi"),
    frequencyMhz = intOrNull("frequencyMhz"), ssid = stringOrNull("ssid"), lossPercent = floatOrNull("lossPercent"),
    room = stringOrNull("room"), networkKey = stringOrNull("networkKey"),
)

private fun SpeedTestResultEntity.values() = ContentValues().apply {
    putId(id)
    put("timestamp", timestamp); put("downloadMbps", downloadMbps); put("uploadMbps", uploadMbps); put("pingMs", pingMs)
    put("jitterMs", jitterMs); put("serverName", serverName); put("rssi", rssi); put("frequencyMhz", frequencyMhz)
    put("ssid", ssid); put("lossPercent", lossPercent); put("room", room); put("networkKey", networkKey)
}

private fun Cursor.surveyProject() = SurveyProjectEntity(
    id = long("id"), name = string("name"), description = stringOrNull("description"), imagePath = stringOrNull("imagePath"),
    createdAt = long("createdAt"), updatedAt = long("updatedAt"), targetSsid = stringOrNull("targetSsid"),
    targetBssid = stringOrNull("targetBssid"), widthMeters = float("widthMeters"), heightMeters = float("heightMeters"),
    stepLengthMeters = float("stepLengthMeters"), mapTopBearingDegrees = float("mapTopBearingDegrees"),
    additionalFloorImagesJson = stringOrNull("additionalFloorImagesJson"),
)

private fun SurveyProjectEntity.values() = ContentValues().apply {
    putId(id)
    put("name", name); put("description", description); put("imagePath", imagePath); put("createdAt", createdAt)
    put("updatedAt", updatedAt); put("targetSsid", targetSsid); put("targetBssid", targetBssid)
    put("widthMeters", widthMeters); put("heightMeters", heightMeters); put("stepLengthMeters", stepLengthMeters)
    put("mapTopBearingDegrees", mapTopBearingDegrees); put("additionalFloorImagesJson", additionalFloorImagesJson)
}

private fun Cursor.surveyPoint() = SurveyPointEntity(
    id = long("id"), projectId = long("projectId"), x = float("x"), y = float("y"), rssi = int("rssi"),
    ssid = stringOrNull("ssid"), bssid = stringOrNull("bssid"), floorId = int("floorId"), timestamp = long("timestamp"),
    label = stringOrNull("label"),
)

private fun SurveyPointEntity.values() = ContentValues().apply {
    putId(id)
    put("projectId", projectId); put("x", x); put("y", y); put("rssi", rssi); put("ssid", ssid); put("bssid", bssid)
    put("floorId", floorId); put("timestamp", timestamp); put("label", label)
}

private fun Cursor.roomReading() = RoomReadingEntity(
    id = string("id"), name = string("name"), averageRssi = int("averageRssi"), minRssi = int("minRssi"),
    linkSpeedMbps = int("linkSpeedMbps"), frequencyMhz = int("frequencyMhz"), ssid = string("ssid"), bssid = string("bssid"),
    samples = int("samples"), timestamp = long("timestamp"), routerMs = floatOrNull("routerMs"), speedMbps = floatOrNull("speedMbps"),
    spotKey = string("spotKey"),
)

private fun RoomReadingEntity.values() = ContentValues().apply {
    put("id", id); put("name", name); put("averageRssi", averageRssi); put("minRssi", minRssi)
    put("linkSpeedMbps", linkSpeedMbps); put("frequencyMhz", frequencyMhz); put("ssid", ssid); put("bssid", bssid)
    put("samples", samples); put("timestamp", timestamp); put("routerMs", routerMs); put("speedMbps", speedMbps); put("spotKey", spotKey)
}
