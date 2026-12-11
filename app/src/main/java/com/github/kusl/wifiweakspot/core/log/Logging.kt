package com.github.kusl.wifiweakspot.core.log

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.ArrayDeque
import java.util.Locale
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Log levels, with the same priorities as `android.util.Log`. */
enum class LogLevel(val priority: Int, val letter: Char) {
    VERBOSE(2, 'V'),
    DEBUG(3, 'D'),
    INFO(4, 'I'),
    WARN(5, 'W'),
    ERROR(6, 'E'),
}

/** One log line, before it is formatted. */
data class LogEntry(
    val timeMillis: Long,
    val level: LogLevel,
    val tag: String,
    val thread: String,
    val message: String,
    val error: Throwable?,
)

/** Where log lines go: logcat, the in-memory recent log, the log file, or nowhere in tests. */
fun interface LogSink {
    fun write(entry: LogEntry)
}

/** The logging switchboard. Nothing here ever leaves the phone unless the user copies or shares it. */
object Logs {
    @Volatile
    var minLevel: LogLevel = LogLevel.DEBUG

    private val sinks = CopyOnWriteArrayList<LogSink>()

    fun install(sink: LogSink) {
        sinks += sink
    }

    fun uninstallAll() = sinks.clear()

    fun isLoggable(level: LogLevel): Boolean = level >= minLevel && sinks.isNotEmpty()

    fun write(level: LogLevel, tag: String, message: String, error: Throwable?) {
        val entry = LogEntry(System.currentTimeMillis(), level, tag, Thread.currentThread().name, message, error)
        for (sink in sinks) {
            try {
                sink.write(entry)
            } catch (_: Exception) {
            }
        }
    }
}

/**
 * A tagged logger: `private val log = Logger("Scanner")`, then `log.d { "Got $n results" }`.
 * Messages are lambdas, so a line below [Logs.minLevel] is never built.
 */
class Logger(val tag: String) {
    inline fun v(message: () -> String) = at(LogLevel.VERBOSE, null, message)
    inline fun d(message: () -> String) = at(LogLevel.DEBUG, null, message)
    inline fun i(message: () -> String) = at(LogLevel.INFO, null, message)
    inline fun w(error: Throwable? = null, message: () -> String) = at(LogLevel.WARN, error, message)
    inline fun e(error: Throwable? = null, message: () -> String) = at(LogLevel.ERROR, error, message)

    inline fun at(level: LogLevel, error: Throwable?, message: () -> String) {
        if (Logs.isLoggable(level)) Logs.write(level, tag, message(), error)
    }
}

/** Formats entries the same way everywhere: `12-11 08:39:02.123 I Scanner [main]: message`. */
object LogFormat {
    private val time = DateTimeFormatter.ofPattern("MM-dd HH:mm:ss.SSS", Locale.ROOT)

    fun line(entry: LogEntry, zone: ZoneId = ZoneId.systemDefault(), withStack: Boolean = false): String = buildString {
        append(time.withZone(zone).format(Instant.ofEpochMilli(entry.timeMillis)))
        append(' ').append(entry.level.letter).append(' ').append(entry.tag)
        append(" [").append(entry.thread).append("]: ").append(entry.message)
        val error = entry.error ?: return@buildString
        if (withStack) {
            append('\n').append(error.stackTraceToString().trimEnd())
        } else {
            append(" (").append(error.javaClass.simpleName)
            error.message?.let { append(": ").append(it) }
            append(')')
        }
    }
}

/** The last [capacity] lines in memory, newest last, for Settings → Log. */
class RecentLogs(private val capacity: Int = 2_000) : LogSink {
    private val lines = ArrayDeque<LogEntry>(capacity)
    private val _version = MutableStateFlow(0L)

    /** Bumps on every new line, so the log screen can follow along live. */
    val version: StateFlow<Long> = _version.asStateFlow()

    override fun write(entry: LogEntry) {
        synchronized(lines) {
            if (lines.size == capacity) lines.removeFirst()
            lines.addLast(entry)
        }
        _version.value++
    }

    fun snapshot(): List<LogEntry> = synchronized(lines) { lines.toList() }

    fun clear() {
        synchronized(lines) { lines.clear() }
        _version.value++
    }
}
