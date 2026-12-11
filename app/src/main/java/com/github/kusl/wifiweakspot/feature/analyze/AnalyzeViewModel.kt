package com.github.kusl.wifiweakspot.feature.analyze

import com.github.kusl.wifiweakspot.core.log.Logger
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.github.kusl.wifiweakspot.core.wifi.WifiNetwork
import com.github.kusl.wifiweakspot.core.wifi.WifiScanner
import com.github.kusl.wifiweakspot.core.wifi.ThrottleState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AnalyzeViewModel(
    private val wifiScanner: WifiScanner,
    private val throttleManager: com.github.kusl.wifiweakspot.core.wifi.ScanThrottleManager,
    private val dao: com.github.kusl.wifiweakspot.core.database.dao.WifiWeakspotDao,
    networkStatusRepository: com.github.kusl.wifiweakspot.core.domain.NetworkStatusRepository
) : ViewModel() {
    private val log = Logger("Networks")

    /** The network this phone is on, so the list and advice can point it out. */
    val connected: StateFlow<com.github.kusl.wifiweakspot.core.model.NetworkStatus> = networkStatusRepository.getCurrentNetworkStatus()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), com.github.kusl.wifiweakspot.core.model.NetworkStatus.Disconnected)

    // BSSID -> History of RSSI (single source of truth, updated only in init)
    private val signalHistory = SignalHistory()
    private val _history = MutableStateFlow<SignalTimeline>(emptyMap())

    // Pure combination - no side effects
    val uiState: StateFlow<AnalyzeUiState> = combine(
        wifiScanner.scanResults,
        wifiScanner.isScanning,
        _history,
        throttleManager.throttleState
    ) { results, isScanning, history, throttle ->
        when {
            results.isEmpty() && isScanning -> AnalyzeUiState.Loading
            results.isNotEmpty() -> AnalyzeUiState.Success(
                networks = results.sortedByDescending { it.level },
                isScanning = isScanning,
                history = history,
                throttleState = throttle
            )
            else -> AnalyzeUiState.Empty(throttleState = throttle)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AnalyzeUiState.Empty()
    )

    init {
        // Single place for history updates and DB persistence
        viewModelScope.launch {
            wifiScanner.scanResults.collect { results ->
                if (results.isEmpty()) return@collect

                val observations = signalHistory.record(results)
                if (observations.isEmpty()) return@collect
                _history.value = signalHistory.snapshot()
                // History keeps one snapshot a minute, so live scanning doesn't flood it.
                val now = com.github.kusl.wifiweakspot.core.util.nowMillis()
                if (now - lastSnapshotAt >= SNAPSHOT_INTERVAL_MS) {
                    lastSnapshotAt = now
                    persistScanResults(observations)
                }
            }
        }
    }

    private var lastSnapshotAt = 0L

    private suspend fun persistScanResults(results: List<WifiNetwork>) {
        withContext(Dispatchers.Default) {
            try {
                dao.saveWifiScans(results.map { it.toHistoryRow() })
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
            }
        }
    }

    fun startScan() {
        log.i { "Scan requested from the Networks screen" }
        if (throttleManager.throttleState.value is ThrottleState.Exhausted) return
        wifiScanner.startScan()
    }

}

sealed interface AnalyzeUiState {
    data object Loading : AnalyzeUiState
    data class Empty(
        val throttleState: com.github.kusl.wifiweakspot.core.wifi.ThrottleState = com.github.kusl.wifiweakspot.core.wifi.ThrottleState.Unknown
    ) : AnalyzeUiState
    data class Success(
        val networks: List<WifiNetwork>,
        val isScanning: Boolean,
        val history: SignalTimeline = emptyMap(),
        val throttleState: com.github.kusl.wifiweakspot.core.wifi.ThrottleState = com.github.kusl.wifiweakspot.core.wifi.ThrottleState.Unknown
    ) : AnalyzeUiState
}

private const val SNAPSHOT_INTERVAL_MS = 60_000L

internal fun WifiNetwork.toHistoryRow() =
    com.github.kusl.wifiweakspot.core.database.entities.WifiScanResultEntity(
        timestamp = timestamp,
        ssid = ssid,
        bssid = bssid,
        rssi = rssi,
        frequency = frequency,
        channelWidth = channelWidth,
        security = security
    )
