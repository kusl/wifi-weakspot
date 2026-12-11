package com.github.kusl.wifiweakspot.core.database

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.github.kusl.wifiweakspot.core.log.Logger

/**
 * The app's SQLite database, `wifiweakspot.db` in app-private storage. Android's own SQLite is used
 * directly: no Room, no annotation processing, nothing for a future Android Gradle Plugin to break.
 *
 * Schema changes: bump [VERSION] and add a step to [onUpgrade]. Never edit an old step.
 */
class AppDatabase(context: Context, name: String? = NAME) : SQLiteOpenHelper(context, name, null, VERSION) {
    private val log = Logger("Database")

    init {
        setWriteAheadLoggingEnabled(true)
    }

    override fun onConfigure(db: SQLiteDatabase) {
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        log.i { "Creating database version $VERSION" }
        SCHEMA.forEach(db::execSQL)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        log.i { "Upgrading database from $oldVersion to $newVersion" }
    }

    override fun onOpen(db: SQLiteDatabase) {
        log.d { "Opened ${db.path}" }
    }

    companion object {
        const val NAME = "wifiweakspot.db"
        const val VERSION = 1

        const val WIFI_SCANS = "wifi_scan_results"
        const val LAN_DEVICES = "lan_devices"
        const val TOOL_RESULTS = "tool_results"
        const val SPEED_TESTS = "speed_test_results"
        const val SURVEY_PROJECTS = "survey_projects"
        const val SURVEY_POINTS = "survey_points"
        const val ROOM_READINGS = "room_readings"
        const val RESTORED_ARCHIVES = "restored_archives"

        val SCHEMA = listOf(
            """CREATE TABLE $WIFI_SCANS (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                timestamp INTEGER NOT NULL,
                ssid TEXT NOT NULL,
                bssid TEXT NOT NULL,
                rssi INTEGER NOT NULL,
                frequency INTEGER NOT NULL,
                channelWidth INTEGER NOT NULL,
                security TEXT NOT NULL,
                vendor TEXT
            )""",
            "CREATE INDEX index_${WIFI_SCANS}_timestamp ON $WIFI_SCANS (timestamp)",
            """CREATE TABLE $LAN_DEVICES (
                ipAddress TEXT NOT NULL,
                macAddress TEXT,
                hostname TEXT,
                vendor TEXT,
                lastSeen INTEGER NOT NULL,
                isOnline INTEGER NOT NULL,
                isTrusted INTEGER NOT NULL DEFAULT 0,
                customName TEXT,
                announcedName TEXT,
                model TEXT,
                services TEXT,
                networkKey TEXT NOT NULL DEFAULT '',
                PRIMARY KEY (networkKey, ipAddress)
            )""",
            """CREATE TABLE $TOOL_RESULTS (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                timestamp INTEGER NOT NULL,
                toolType TEXT NOT NULL,
                target TEXT NOT NULL,
                resultJson TEXT NOT NULL,
                isSuccess INTEGER NOT NULL,
                networkKey TEXT
            )""",
            """CREATE TABLE $SPEED_TESTS (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                timestamp INTEGER NOT NULL,
                downloadMbps REAL NOT NULL,
                uploadMbps REAL NOT NULL,
                pingMs REAL NOT NULL,
                jitterMs REAL NOT NULL,
                serverName TEXT NOT NULL,
                rssi INTEGER,
                frequencyMhz INTEGER,
                ssid TEXT,
                lossPercent REAL,
                room TEXT,
                networkKey TEXT
            )""",
            """CREATE TABLE $SURVEY_PROJECTS (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                description TEXT,
                imagePath TEXT,
                createdAt INTEGER NOT NULL,
                updatedAt INTEGER NOT NULL,
                targetSsid TEXT,
                targetBssid TEXT,
                widthMeters REAL NOT NULL DEFAULT 10.0,
                heightMeters REAL NOT NULL DEFAULT 10.0,
                stepLengthMeters REAL NOT NULL DEFAULT 0.7,
                mapTopBearingDegrees REAL NOT NULL DEFAULT 0.0,
                additionalFloorImagesJson TEXT
            )""",
            """CREATE TABLE $SURVEY_POINTS (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                projectId INTEGER NOT NULL REFERENCES $SURVEY_PROJECTS (id) ON DELETE CASCADE,
                x REAL NOT NULL,
                y REAL NOT NULL,
                rssi INTEGER NOT NULL,
                ssid TEXT,
                bssid TEXT,
                floorId INTEGER NOT NULL DEFAULT 1,
                timestamp INTEGER NOT NULL,
                label TEXT
            )""",
            "CREATE INDEX index_${SURVEY_POINTS}_projectId ON $SURVEY_POINTS (projectId)",
            """CREATE TABLE $ROOM_READINGS (
                id TEXT NOT NULL PRIMARY KEY,
                name TEXT NOT NULL,
                averageRssi INTEGER NOT NULL,
                minRssi INTEGER NOT NULL,
                linkSpeedMbps INTEGER NOT NULL,
                frequencyMhz INTEGER NOT NULL,
                ssid TEXT NOT NULL,
                bssid TEXT NOT NULL,
                samples INTEGER NOT NULL,
                timestamp INTEGER NOT NULL,
                routerMs REAL,
                speedMbps REAL,
                spotKey TEXT NOT NULL
            )""",
            """CREATE TABLE $RESTORED_ARCHIVES (
                archiveId TEXT NOT NULL PRIMARY KEY,
                restoredAt INTEGER NOT NULL
            )""",
        )
    }
}
