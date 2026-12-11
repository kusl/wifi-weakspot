package com.github.kusl.wifiweakspot.core.log

import android.util.Log
import java.io.File
import java.io.FileWriter
import java.util.concurrent.Executors

/** Sends lines to logcat as `WifiWeakspot.<tag>`, so `adb logcat -s 'WifiWeakspot.*'` shows them all. */
object LogcatSink : LogSink {
    override fun write(entry: LogEntry) {
        val text = if (entry.error == null) entry.message else entry.message + '\n' + Log.getStackTraceString(entry.error)
        Log.println(entry.level.priority, "WifiWeakspot.${entry.tag}", text)
    }
}

/**
 * Keeps the log in app-private storage so it survives a crash or a restart. Two files of at most
 * [maxBytes] each: when `app.log` is full it becomes `app.log.1`. Writes happen on one background
 * thread, so logging never touches disk on the caller's thread.
 */
class FileLogSink(private val folder: File, private val maxBytes: Long = 512 * 1024) : LogSink {
    private val writer = Executors.newSingleThreadExecutor { runnable -> Thread(runnable, "log-writer").apply { isDaemon = true } }
    private val current get() = File(folder, "app.log")
    private val previous get() = File(folder, "app.log.1")

    override fun write(entry: LogEntry) {
        val line = LogFormat.line(entry, withStack = true) + '\n'
        writer.execute {
            try {
                if (!folder.isDirectory) folder.mkdirs()
                if (current.length() > maxBytes) {
                    previous.delete()
                    current.renameTo(previous)
                }
                FileWriter(current, true).use { it.write(line) }
            } catch (_: Exception) {
            }
        }
    }

    /** Both files, oldest first, as one text. Call off the main thread. */
    fun readAll(): String = buildString {
        for (file in listOf(previous, current)) if (file.isFile) append(file.readText())
    }

    fun clear() {
        writer.execute {
            previous.delete()
            current.delete()
        }
    }
}
