package com.github.kusl.wifiweakspot.core.rooms

import com.github.kusl.wifiweakspot.core.database.RoomReadingDaoFake
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class RoomRemovalTest {
    private fun reading(id: String, timestamp: Long = 1) =
        RoomReading(id, "Kitchen", -75, -78, 100, 5180, "Home", "ap", 4, timestamp)

    @Test fun removingRoomCannotRevealOldCheckAndUndoRestoresHistory() = runTest {
        val fake = RoomReadingDaoFake()
        val repo = RoomCheckRepository(fake.dao)
        val before = reading("before")
        val after = before.copy(id = "after", averageRssi = -60, timestamp = 2)
        val otherHome = before.copy(id = "other-home", ssid = "Office")
        val otherRoom = before.copy(id = "other-room", name = "Bedroom")
        repo.saveAll(listOf(before, after, otherHome, otherRoom))
        repo.deleteSpot(after.spotKey)
        assertEquals(setOf(otherHome.id, otherRoom.id), repo.readings.first().map { it.id }.toSet())
        repo.saveAll(listOf(before, after))
        repo.saveAll(listOf(before, after))
        assertEquals(4, repo.readings.first().size)
        assertEquals(listOf(before, after), repo.readings.first().filter { it.spotKey == after.spotKey })
    }
}
