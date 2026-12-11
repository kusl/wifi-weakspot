package com.github.kusl.wifiweakspot

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.text.intl.Locale
import com.github.kusl.wifiweakspot.core.log.Logger
import com.github.kusl.wifiweakspot.core.permissions.rememberAndroidPermissionLaunchers
import com.github.kusl.wifiweakspot.core.platform.LocalPermissionLaunchers
import com.github.kusl.wifiweakspot.di.LocalAppContainer

class MainActivity : ComponentActivity() {
    private val log = Logger("MainActivity")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        log.i { "onCreate (restored=${savedInstanceState != null})" }
        enableEdgeToEdge()
        val container = (application as WifiWeakspotApp).container
        setContent {
            val tag = LocalConfiguration.current.locales.takeUnless { it.isEmpty }?.get(0)?.toLanguageTag()
            val locale = tag?.let(::Locale) ?: LocalLocale.current
            CompositionLocalProvider(LocalAppContainer provides container) {
                CompositionLocalProvider(LocalPermissionLaunchers provides rememberAndroidPermissionLaunchers()) {
                    App(locale)
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        log.d { "onStart" }
    }

    override fun onStop() {
        log.d { "onStop" }
        super.onStop()
    }
}
