package com.github.kusl.wifiweakspot.core.database

import android.app.Application
import com.github.kusl.wifiweakspot.core.database.dao.RestoredMap
import com.github.kusl.wifiweakspot.core.database.entities.LanDeviceEntity
import com.github.kusl.wifiweakspot.core.database.entities.RoomReadingEntity
import com.github.kusl.wifiweakspot.core.database.entities.SpeedTestResultEntity
import com.github.kusl.wifiweakspot.core.database.entities.SurveyPointEntity
import com.github.kusl.wifiweakspot.core.database.entities.SurveyProjectEntity
import com.github.kusl.wifiweakspot.core.database.entities.WifiScanResultEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35])
class SqliteWifiWeakspotDaoTest {
    private lateinit var database: AppDatabase
    private lateinit var dao: SqliteWifiWeakspotDao

    @Before
    fun setUp() {
        database = AppDatabase(RuntimeEnvironment.getApplication(), name = null)
        dao = SqliteWifiWeakspotDao(database, Dispatchers.Unconfined)
    }

    @After
    fun tearDown() = database.close()

    private fun reading(id: String, name: String = "Kitchen", rssi: Int = -60, time: Long = 1) =
        RoomReadingEntity(id, name, rssi, rssi - 3, 400, 5180, "Home", "aa:bb", 5, time, spotKey = "home:${name.lowercase()}")

    private fun project(name: String = "Home") =
        SurveyProjectEntity(name = name, description = null, imagePath = null, createdAt = 1, updatedAt = 1)

    private fun point(projectId: Long, rssi: Int = -55) =
        SurveyPointEntity(projectId = projectId, x = 0.5f, y = 0.5f, rssi = rssi, ssid = "Home", bssid = "aa:bb", timestamp = 1)

    @Test
    fun scansAreTrimmedToTheNewest3000() = runBlocking {
        val scans = (1..3_010).map { WifiScanResultEntity(timestamp = it.toLong(), ssid = "n$it", bssid = "b$it", rssi = -50, frequency = 2412, channelWidth = 20, security = "WPA2") }
        dao.saveWifiScans(scans)
        val kept = dao.getRecentWifiScans().first()
        assertEquals(3_000, kept.size)
        assertEquals(3_010L, kept.first().timestamp)
        assertEquals(11L, kept.last().timestamp)
    }

    @Test
    fun missingReadingsAreAddedButExistingOnesWin() = runBlocking {
        dao.upsertRoomReading(reading("a", rssi = -40))
        dao.insertMissingRoomReadings(listOf(reading("a", rssi = -90), reading("b", time = 2)))
        val rows = dao.snapshotRoomReadings()
        assertEquals(listOf("a", "b"), rows.map { it.id })
        assertEquals(-40, rows.first().averageRssi)
        dao.deleteRoomReadingsBySpot("home:kitchen")
        assertTrue(dao.snapshotRoomReadings().isEmpty())
    }

    @Test
    fun deletingAMapDeletesItsPoints() = runBlocking {
        val id = dao.insertSurveyProject(project())
        dao.insertSurveyPoint(point(id))
        dao.insertSurveyPoint(point(id, -70))
        assertEquals(2, dao.getPointsForProject(id).first().size)
        dao.deleteProject(dao.getAllProjects().first().single())
        assertTrue(dao.getAllPoints().first().isEmpty())
    }

    @Test
    fun anArchiveIsRestoredOnlyOnce() = runBlocking {
        val map = RestoredMap(project("Restored"), listOf(point(0), point(0, -80)))
        assertTrue(dao.restoreArchive("archive-0000000001", listOf(map), listOf(reading("r1"))))
        assertFalse(dao.restoreArchive("archive-0000000001", listOf(map), listOf(reading("r2"))))
        assertTrue(dao.isArchiveRestored("archive-0000000001"))
        val snapshot = dao.snapshotForBackup()
        assertEquals(listOf("Restored"), snapshot.projects.map { it.name })
        assertEquals(setOf(snapshot.projects.single().id), snapshot.points.map { it.projectId }.toSet())
        assertEquals(listOf("r1"), snapshot.roomReadings.map { it.id })
    }

    @Test
    fun clearingHistoryKeepsMapsAndRooms() = runBlocking {
        dao.saveLanDevices(listOf(LanDeviceEntity("192.168.1.2", null, "printer", null, 1, true, networkKey = "home")))
        dao.insertSpeedTest(SpeedTestResultEntity(timestamp = 1, downloadMbps = -1f, uploadMbps = -1f, pingMs = 3f, jitterMs = 1f, serverName = "Router 192.168.1.1", networkKey = "home"))
        dao.upsertRoomReading(reading("keep"))
        dao.insertSurveyProject(project())
        assertEquals(1, dao.countSpeedTests().first())
        assertEquals("Router 192.168.1.1", dao.getLatestRouterTest("home").first()?.serverName)
        dao.clearHistory()
        assertEquals(0, dao.countSpeedTests().first())
        assertNull(dao.getLanDevice("192.168.1.2", "home"))
        assertEquals(1, dao.snapshotRoomReadings().size)
        assertEquals(1, dao.getAllProjects().first().size)
    }

    @Test
    fun observedQueriesEmitAgainAfterAWrite() = runBlocking {
        val before = dao.getAllRoomReadings().first()
        dao.upsertRoomReading(reading("new"))
        val after = dao.getAllRoomReadings().first()
        assertTrue(before.isEmpty())
        assertEquals(listOf("new"), after.map { it.id })
    }
}
