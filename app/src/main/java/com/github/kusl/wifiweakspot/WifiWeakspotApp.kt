package com.github.kusl.wifiweakspot

import android.app.Application
import android.os.Build
import android.os.StrictMode
import com.github.kusl.wifiweakspot.core.log.FileLogSink
import com.github.kusl.wifiweakspot.core.log.LogLevel
import com.github.kusl.wifiweakspot.core.log.LogcatSink
import com.github.kusl.wifiweakspot.core.log.Logger
import com.github.kusl.wifiweakspot.core.log.Logs
import com.github.kusl.wifiweakspot.core.log.RecentLogs
import com.github.kusl.wifiweakspot.di.AppContainer
import java.io.File

class WifiWeakspotApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        val recent = RecentLogs()
        val file = FileLogSink(File(filesDir, "logs"))
        Logs.minLevel = if (BuildConfig.DEBUG) LogLevel.VERBOSE else LogLevel.DEBUG
        Logs.install(LogcatSink)
        Logs.install(recent)
        Logs.install(file)

        val log = Logger("App")
        log.i { "WiFi Weakspot ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) starting as ${BuildConfig.APPLICATION_ID}" }
        log.i { "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) on ${Build.MANUFACTURER} ${Build.MODEL}" }

        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            log.e(error) { "Crash on ${thread.name}" }
            previous?.uncaughtException(thread, error)
        }

        if (BuildConfig.DEBUG) {
            StrictMode.setThreadPolicy(StrictMode.ThreadPolicy.Builder().detectAll().penaltyLog().build())
        }
        container = AppContainer(this, recent, file)
    }
}
