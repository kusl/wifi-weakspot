package com.github.kusl.wifiweakspot.core.database.dao

import com.github.kusl.wifiweakspot.core.database.entities.LanDeviceEntity
import com.github.kusl.wifiweakspot.core.database.entities.RoomReadingEntity
import com.github.kusl.wifiweakspot.core.database.entities.SpeedTestResultEntity
import com.github.kusl.wifiweakspot.core.database.entities.SurveyPointEntity
import com.github.kusl.wifiweakspot.core.database.entities.SurveyProjectEntity
import com.github.kusl.wifiweakspot.core.database.entities.ToolResultEntity
import com.github.kusl.wifiweakspot.core.database.entities.WifiScanResultEntity
import kotlinx.coroutines.flow.Flow

/** Everything that reads or writes the database. `Flow` queries emit again whenever their tables change. */
interface WifiWeakspotDao {
    // Wi-Fi scans: the newest 3,000 observations are kept.
    suspend fun saveWifiScans(results: List<WifiScanResultEntity>)
    fun getRecentWifiScans(): Flow<List<WifiScanResultEntity>>

    // Devices on the local network: named or trusted devices are kept, the newest 1,000 others too.
    suspend fun saveLanDevices(devices: List<LanDeviceEntity>)
    fun countLatestLanDevices(networkKey: String): Flow<Int?>
    fun getAllLanDevices(): Flow<List<LanDeviceEntity>>
    suspend fun getLanDevice(ip: String, networkKey: String): LanDeviceEntity?
    suspend fun renameLanDevice(ip: String, networkKey: String, name: String?)

    // Ping, DNS and port checks: the newest 1,000 are kept.
    suspend fun insertToolResult(result: ToolResultEntity)
    suspend fun getLatestPortScan(host: String, networkKey: String): ToolResultEntity?
    fun getToolHistory(): Flow<List<ToolResultEntity>>

    // Router checks: the newest 1,000 are kept.
    suspend fun insertSpeedTest(result: SpeedTestResultEntity): Long
    fun countSpeedTests(): Flow<Int>
    fun getLatestRouterTest(networkKey: String): Flow<SpeedTestResultEntity?>
    suspend fun tagSpeedTest(id: Long, room: String?)
    fun getSpeedTestHistory(): Flow<List<SpeedTestResultEntity>>

    /** Everything the History screen lists, in one transaction. Maps and rooms stay. */
    suspend fun clearHistory()

    // Room readings
    fun getAllRoomReadings(): Flow<List<RoomReadingEntity>>
    suspend fun snapshotRoomReadings(): List<RoomReadingEntity>
    suspend fun upsertRoomReading(reading: RoomReadingEntity)
    suspend fun upsertRoomReadings(readings: List<RoomReadingEntity>)
    /** Adds readings whose ID is new; an existing reading always wins. */
    suspend fun insertMissingRoomReadings(readings: List<RoomReadingEntity>)
    suspend fun deleteRoomReadingsBySpot(spotKey: String)
    suspend fun deleteRoomReading(id: String)
    suspend fun clearRoomReadings()

    // Coverage maps
    suspend fun insertSurveyProject(project: SurveyProjectEntity): Long
    fun getAllProjects(): Flow<List<SurveyProjectEntity>>
    suspend fun updateSurveyProject(project: SurveyProjectEntity)
    suspend fun markSurveyProjectUsed(projectId: Long, timestamp: Long)
    /** Points measured against the old network are deleted with the switch, in one transaction. */
    suspend fun replaceSurveyTarget(project: SurveyProjectEntity)
    suspend fun deleteSurveyPoint(pointId: Long)
    suspend fun updateSurveyPoint(point: SurveyPointEntity)
    suspend fun insertSurveyPoint(point: SurveyPointEntity)
    fun getPointsForProject(projectId: Long): Flow<List<SurveyPointEntity>>
    fun getAllPoints(): Flow<List<SurveyPointEntity>>
    suspend fun deleteFloorPoints(projectId: Long, floorId: Int)
    suspend fun deletePointsForProject(projectId: Long)
    /** Deletes the map and, through the foreign key, its points. */
    suspend fun deleteProject(project: SurveyProjectEntity)

    // Backup
    /** Maps, their points and room readings, read in one transaction so they agree with each other. */
    suspend fun snapshotForBackup(): BackupSnapshot
    suspend fun isArchiveRestored(archiveId: String): Boolean
    /**
     * Adds the maps as new copies, the room readings that are missing, and marks the archive as restored,
     * all in one transaction. Returns false, writing nothing, when the archive was already restored.
     */
    suspend fun restoreArchive(archiveId: String, maps: List<RestoredMap>, readings: List<RoomReadingEntity>): Boolean
}

data class BackupSnapshot(
    val projects: List<SurveyProjectEntity>,
    val points: List<SurveyPointEntity>,
    val roomReadings: List<RoomReadingEntity>,
)

/** A map from a backup, with points whose `projectId` is filled in when the map is inserted. */
data class RestoredMap(val project: SurveyProjectEntity, val points: List<SurveyPointEntity>)
