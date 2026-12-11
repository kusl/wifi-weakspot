package com.github.kusl.wifiweakspot.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.github.kusl.wifiweakspot.BuildConfig
import com.github.kusl.wifiweakspot.core.log.FileLogSink
import com.github.kusl.wifiweakspot.core.log.LogEntry
import com.github.kusl.wifiweakspot.core.log.LogFormat
import com.github.kusl.wifiweakspot.core.log.LogLevel
import com.github.kusl.wifiweakspot.core.log.Logger
import com.github.kusl.wifiweakspot.core.log.RecentLogs
import com.github.kusl.wifiweakspot.core.platform.PlatformActions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.sample
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/** What the log screen shows: the recent lines that pass the level filter, newest last. */
data class LogUiState(val lines: List<LogEntry> = emptyList(), val minLevel: LogLevel = LogLevel.DEBUG, val total: Int = 0)

@OptIn(FlowPreview::class)
class LogViewModel(
    private val recent: RecentLogs,
    private val file: FileLogSink,
    private val platform: PlatformActions,
) : ViewModel() {
    private val log = Logger("LogScreen")
    private val minLevel = MutableStateFlow(LogLevel.DEBUG)

    val state: StateFlow<LogUiState> = combine(recent.version.sample(250), minLevel) { _, level ->
        val all = recent.snapshot()
        LogUiState(all.filter { it.level >= level }, level, all.size)
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LogUiState())

    fun setMinLevel(level: LogLevel) {
        minLevel.value = level
    }

    /** The in-memory log as plain text, with a header that identifies the build and the phone. */
    fun recentText(): String = header() + recent.snapshot().joinToString("\n") { LogFormat.line(it, withStack = true) }

    /** Copies the newest part of the log; the clipboard can't hold more than a few hundred kilobytes. */
    fun copy(label: String) {
        val full = recentText()
        val text = if (full.length <= MAX_CLIPBOARD_CHARS) full else "…\n" + full.takeLast(MAX_CLIPBOARD_CHARS)
        platform.copyToClipboard(label, text)
        log.i { "Copied ${text.length} characters of log to the clipboard" }
    }

    /** Shares the log file, which also holds lines from before the last restart or crash. */
    fun shareFile(title: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val text = withContext(Dispatchers.IO) { header() + file.readAll() }
            val name = "wifi-weakspot-log-${FileStamp.format(Instant.now())}.txt"
            onResult(platform.shareTextFile(name, text, title))
        }
    }

    fun clear() {
        log.w { "Log cleared by the user" }
        recent.clear()
        file.clear()
    }

    private fun header() = buildString {
        append("WiFi Weakspot ").append(BuildConfig.VERSION_NAME).append(" (").append(BuildConfig.VERSION_CODE).append(")\n")
        append("Android ").append(android.os.Build.VERSION.RELEASE).append(" (API ").append(android.os.Build.VERSION.SDK_INT).append(") on ")
        append(android.os.Build.MANUFACTURER).append(' ').append(android.os.Build.MODEL).append("\n\n")
    }

    private companion object {
        const val MAX_CLIPBOARD_CHARS = 200_000
        val FileStamp: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss").withZone(ZoneOffset.UTC)
    }
}
