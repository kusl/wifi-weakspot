package com.github.kusl.wifiweakspot.feature.linktest

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri
import com.github.kusl.wifiweakspot.core.log.Logger

private val log = Logger("SpeedTestPage")

/** fast.com in a locked-down WebView: no file access, no pop-ups, and links to other sites open in the browser. */
@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun SpeedTestWebPage(url: String, modifier: Modifier) {
    if (!isSpeedTestPage(url.toUri())) return
    val webViewRef = remember { arrayOfNulls<WebView>(1) }
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                androidx.lifecycle.Lifecycle.Event.ON_PAUSE -> webViewRef[0]?.onPause()
                androidx.lifecycle.Lifecycle.Event.ON_RESUME -> webViewRef[0]?.onResume()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    AndroidView(
        factory = { context ->
            WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                settings.javaScriptCanOpenWindowsAutomatically = false
                settings.setSupportMultipleWindows(false)
                settings.safeBrowsingEnabled = true
                settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                        val target = request.url
                        if (isSpeedTestPage(target)) return false
                        log.d { "Blocked navigation to ${target.host} inside the speed test page" }
                        if (request.isForMainFrame && request.hasGesture() && target.scheme == "https") {
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, target).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                                .onFailure { log.w(it) { "No app could open ${target.host}" } }
                        }
                        return true
                    }
                }
                log.i { "Loading $url" }
                loadUrl(url)
                webViewRef[0] = this
            }
        },
        onRelease = {
            it.stopLoading()
            it.onPause()
            it.loadUrl("about:blank")
            it.destroy()
            webViewRef[0] = null
        },
        modifier = modifier
    )
}

private fun isSpeedTestPage(uri: Uri): Boolean =
    uri.scheme == "https" && uri.userInfo == null && (uri.port == -1 || uri.port == 443) &&
        uri.host?.lowercase() in setOf("fast.com", "www.fast.com")
