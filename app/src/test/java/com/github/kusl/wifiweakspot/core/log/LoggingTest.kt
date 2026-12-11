package com.github.kusl.wifiweakspot.core.log

import java.time.ZoneOffset
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LoggingTest {
    @After
    fun tearDown() {
        Logs.uninstallAll()
        Logs.minLevel = LogLevel.DEBUG
    }

    @Test
    fun linesBelowTheMinimumLevelAreNeverBuilt() {
        val recent = RecentLogs()
        Logs.install(recent)
        Logs.minLevel = LogLevel.INFO
        var built = 0
        val log = Logger("Test")
        log.d { built++; "debug" }
        log.i { built++; "info" }
        log.e(IllegalStateException("boom")) { built++; "error" }
        assertEquals(2, built)
        assertEquals(listOf(LogLevel.INFO, LogLevel.ERROR), recent.snapshot().map { it.level })
    }

    @Test
    fun recentLogsKeepsOnlyTheNewestLines() {
        val recent = RecentLogs(capacity = 3)
        Logs.install(recent)
        val log = Logger("Test")
        repeat(5) { n -> log.i { "line $n" } }
        assertEquals(listOf("line 2", "line 3", "line 4"), recent.snapshot().map { it.message })
        recent.clear()
        assertTrue(recent.snapshot().isEmpty())
    }

    @Test
    fun aBrokenSinkDoesNotStopTheOthers() {
        val recent = RecentLogs()
        Logs.install { error("sink is broken") }
        Logs.install(recent)
        Logger("Test").w { "still logged" }
        assertEquals("still logged", recent.snapshot().single().message)
    }

    @Test
    fun formatShowsTimeLevelTagThreadAndError() {
        val entry = LogEntry(0L, LogLevel.WARN, "Scanner", "main", "Scan refused", IllegalStateException("throttled"))
        assertEquals(
            "01-01 00:00:00.000 W Scanner [main]: Scan refused (IllegalStateException: throttled)",
            LogFormat.line(entry, ZoneOffset.UTC),
        )
        val withStack = LogFormat.line(entry, ZoneOffset.UTC, withStack = true)
        assertTrue(withStack.startsWith("01-01 00:00:00.000 W Scanner [main]: Scan refused\njava.lang.IllegalStateException: throttled"))
    }
}
