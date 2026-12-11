package com.github.kusl.wifiweakspot.di

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.github.kusl.wifiweakspot.core.backup.AndroidBackupService
import com.github.kusl.wifiweakspot.core.backup.BackupService
import com.github.kusl.wifiweakspot.core.data.AndroidNetworkStatusRepository
import com.github.kusl.wifiweakspot.core.database.AppDatabase
import com.github.kusl.wifiweakspot.core.database.SqliteWifiWeakspotDao
import com.github.kusl.wifiweakspot.core.database.dao.WifiWeakspotDao
import com.github.kusl.wifiweakspot.core.datastore.SettingsRepository
import com.github.kusl.wifiweakspot.core.datastore.createDataStore
import com.github.kusl.wifiweakspot.core.designsystem.AndroidPlatformTheme
import com.github.kusl.wifiweakspot.core.domain.NetworkStatusRepository
import com.github.kusl.wifiweakspot.core.export.AndroidExportManager
import com.github.kusl.wifiweakspot.core.export.ExportManager
import com.github.kusl.wifiweakspot.core.lan.AndroidLanScanner
import com.github.kusl.wifiweakspot.core.log.FileLogSink
import com.github.kusl.wifiweakspot.core.log.Logger
import com.github.kusl.wifiweakspot.core.log.RecentLogs
import com.github.kusl.wifiweakspot.core.permissions.AndroidPermissionGate
import com.github.kusl.wifiweakspot.core.permissions.PermissionGate
import com.github.kusl.wifiweakspot.core.platform.AndroidPlatformActions
import com.github.kusl.wifiweakspot.core.platform.PlatformActions
import com.github.kusl.wifiweakspot.core.platform.PlatformTheme
import com.github.kusl.wifiweakspot.core.rooms.RoomCheckRepository
import com.github.kusl.wifiweakspot.core.root.AndroidRootAccess
import com.github.kusl.wifiweakspot.core.root.RootAccess
import com.github.kusl.wifiweakspot.core.router.AndroidRouterProbe
import com.github.kusl.wifiweakspot.core.tools.AndroidDnsClient
import com.github.kusl.wifiweakspot.core.tools.AndroidPingClient
import com.github.kusl.wifiweakspot.core.tools.AndroidPortScanner
import com.github.kusl.wifiweakspot.core.wifi.AndroidRadioMonitor
import com.github.kusl.wifiweakspot.core.wifi.AndroidScanThrottleManager
import com.github.kusl.wifiweakspot.core.wifi.AndroidWifiScanner
import com.github.kusl.wifiweakspot.core.wifi.RadioMonitor
import com.github.kusl.wifiweakspot.core.wifi.ScanThrottleManager
import com.github.kusl.wifiweakspot.core.wifi.WifiScanner
import com.github.kusl.wifiweakspot.feature.analyze.AnalyzeViewModel
import com.github.kusl.wifiweakspot.feature.lan.LanDeviceDetailViewModel
import com.github.kusl.wifiweakspot.feature.lan.LanViewModel
import com.github.kusl.wifiweakspot.feature.linktest.LinkTestViewModel
import com.github.kusl.wifiweakspot.feature.overview.OverviewViewModel
import com.github.kusl.wifiweakspot.feature.settings.BackupViewModel
import com.github.kusl.wifiweakspot.feature.settings.LogViewModel
import com.github.kusl.wifiweakspot.feature.survey.SurveyViewModel
import com.github.kusl.wifiweakspot.feature.tools.ToolsViewModel
import com.github.kusl.wifiweakspot.feature.walk.WalkViewModel
import kotlin.reflect.KClass

/**
 * Every long-lived object in the app, wired by hand and created on first use. Created once in [com.github.kusl.wifiweakspot.WifiWeakspotApp];
 * screens reach it through [inject] and [appViewModel].
 */
class AppContainer(
    private val app: Application,
    val recentLogs: RecentLogs,
    val logFile: FileLogSink,
) {
    private val log = Logger("Container")

    val settings by lazy { SettingsRepository(createDataStore(app)) }
    val dao: WifiWeakspotDao by lazy { SqliteWifiWeakspotDao(AppDatabase(app)) }
    val rooms by lazy { RoomCheckRepository(dao) }
    val backup: BackupService by lazy { AndroidBackupService(app, dao) }

    val rootAccess: RootAccess by lazy { AndroidRootAccess(app) }
    val throttleManager: ScanThrottleManager by lazy { AndroidScanThrottleManager(app, rootAccess) }
    val wifiScanner: WifiScanner by lazy { AndroidWifiScanner(app, rootAccess, throttleManager::recordScan) }
    val networkStatus: NetworkStatusRepository by lazy { AndroidNetworkStatusRepository(app) }
    val radioMonitor: RadioMonitor by lazy { AndroidRadioMonitor(app) }

    val permissionGate: PermissionGate by lazy { AndroidPermissionGate(app) }
    val exportManager: ExportManager by lazy { AndroidExportManager(app) }
    val platformActions: PlatformActions by lazy { AndroidPlatformActions(app) }
    val platformTheme: PlatformTheme by lazy { AndroidPlatformTheme() }

    @Suppress("UNCHECKED_CAST")
    fun <T : Any> resolve(type: KClass<T>): T = when (type) {
        SettingsRepository::class -> settings
        WifiWeakspotDao::class -> dao
        RoomCheckRepository::class -> rooms
        BackupService::class -> backup
        RootAccess::class -> rootAccess
        ScanThrottleManager::class -> throttleManager
        WifiScanner::class -> wifiScanner
        NetworkStatusRepository::class -> networkStatus
        RadioMonitor::class -> radioMonitor
        PermissionGate::class -> permissionGate
        ExportManager::class -> exportManager
        PlatformActions::class -> platformActions
        PlatformTheme::class -> platformTheme
        RecentLogs::class -> recentLogs
        FileLogSink::class -> logFile
        else -> error("AppContainer does not provide ${type.qualifiedName}")
    } as T

    @Suppress("UNCHECKED_CAST")
    fun <VM : ViewModel> createViewModel(type: KClass<VM>): VM {
        log.d { "Creating ${type.simpleName}" }
        return when (type) {
            OverviewViewModel::class -> OverviewViewModel(networkStatus, dao, wifiScanner)
            AnalyzeViewModel::class -> AnalyzeViewModel(wifiScanner, throttleManager, dao, networkStatus)
            WalkViewModel::class -> WalkViewModel(networkStatus, rooms)
            SurveyViewModel::class -> SurveyViewModel(wifiScanner, dao, exportManager, networkStatus)
            LinkTestViewModel::class -> LinkTestViewModel(networkStatus, AndroidRouterProbe(), dao, rooms)
            ToolsViewModel::class -> ToolsViewModel(AndroidPingClient(), AndroidDnsClient(), AndroidPortScanner(), dao, networkStatus, permissionGate)
            LanViewModel::class -> LanViewModel(AndroidLanScanner(app), dao, networkStatus)
            LanDeviceDetailViewModel::class -> LanDeviceDetailViewModel(dao, networkStatus)
            BackupViewModel::class -> BackupViewModel(backup)
            LogViewModel::class -> LogViewModel(recentLogs, logFile, platformActions)
            else -> error("AppContainer can't create ${type.qualifiedName}")
        } as VM
    }
}

val LocalAppContainer = staticCompositionLocalOf<AppContainer> { error("AppContainer is not provided") }

/** A long-lived object from the [AppContainer], picked by type. */
@Composable
inline fun <reified T : Any> inject(): T = LocalAppContainer.current.resolve(T::class)

/** A view model scoped to the current screen, built by the [AppContainer]. */
@Composable
inline fun <reified VM : ViewModel> appViewModel(): VM {
    val container = LocalAppContainer.current
    return viewModel { container.createViewModel(VM::class) }
}
