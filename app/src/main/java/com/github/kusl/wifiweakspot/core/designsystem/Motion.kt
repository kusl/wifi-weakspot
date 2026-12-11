package com.github.kusl.wifiweakspot.core.designsystem

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import com.github.kusl.wifiweakspot.core.log.Logger

private val log = Logger("Motion")

@Composable
fun rememberSystemMotionReduced(): Boolean {
    val resolver = LocalContext.current.contentResolver
    fun readScale() = runCatching { Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) <= 0f }.getOrDefault(false)
    var reduced by remember(resolver) { mutableStateOf(readScale()) }
    DisposableEffect(resolver) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) { reduced = readScale() }
        }
        val uri = Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE)
        if (uri != null) {
            runCatching { resolver.registerContentObserver(uri, false, observer) }
                .onFailure { log.w(it) { "Could not watch the animator duration scale" } }
        }
        onDispose {
            runCatching { resolver.unregisterContentObserver(observer) }
                .onFailure { log.w(it) { "Could not stop watching the animator duration scale" } }
        }
    }
    return reduced
}

