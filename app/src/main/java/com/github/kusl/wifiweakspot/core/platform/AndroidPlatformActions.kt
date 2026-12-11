package com.github.kusl.wifiweakspot.core.platform

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri
import android.provider.Settings
import android.widget.Toast
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import com.github.kusl.wifiweakspot.core.log.Logger

class AndroidPlatformActions(private val context: Context) : PlatformActions {
    private val log = Logger("Platform")

    private fun open(action: String, data: Uri? = null) {
        val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).apply { if (data != null) setData(data) }
        // Some phones hide a settings page; fall back to the main Settings screen.
        runCatching { context.startActivity(intent) }
            .onFailure { error ->
                log.w(error) { "Could not open $action; falling back to Settings" }
                runCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    .onFailure { log.e(it) { "Could not open Settings either" } }
            }
    }

    override fun openWifiSettings() = open(Settings.ACTION_WIFI_SETTINGS)
    override fun openLocationSettings() = open(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
    override fun openAppSettings() = open(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
    override fun openDeveloperOptions() = open(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)
    override fun openDeviceInfo() = open(Settings.ACTION_DEVICE_INFO_SETTINGS)

    override fun share(text: String, title: String) {
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
        runCatching { context.startActivity(Intent.createChooser(send, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            .onFailure { log.w(it) { "Could not open the share sheet" } }
    }

    override suspend fun shareImage(image: ImageBitmap, title: String): Boolean {
        val file = withContext(Dispatchers.IO) {
            var output: File? = null
            try {
                val folder = File(context.cacheDir, "shared").apply { check(isDirectory || mkdirs()) }
                runCatching {
                    val cutoff = System.currentTimeMillis() - 24L * 60 * 60 * 1000
                    folder.listFiles { file -> file.name.startsWith("map-") && file.name.endsWith(".png") && file.lastModified() < cutoff }
                        ?.forEach { it.delete() }
                }.onFailure { log.w(it) { "Could not prune old shared map images" } }
                output = File.createTempFile("map-", ".png", folder)
                output.outputStream().use { stream ->
                    check(image.asAndroidBitmap().compress(android.graphics.Bitmap.CompressFormat.PNG, 100, stream))
                }
                output
            } catch (cancelled: CancellationException) {
                output?.delete()
                throw cancelled
            } catch (_: Exception) {
                output?.delete()
                null
            }
        } ?: return false
        return try {
            val uri = androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val send = Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, uri)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                .apply { clipData = ClipData.newRawUri(title, uri) }
            context.startActivity(Intent.createChooser(send, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION))
            true
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            file.delete()
            false
        }
    }

    override suspend fun shareTextFile(fileName: String, text: String, title: String): Boolean {
        val file = withContext(Dispatchers.IO) {
            runCatching {
                val folder = File(context.cacheDir, "shared").apply { check(isDirectory || mkdirs()) }
                File(folder, fileName.replace(Regex("[^A-Za-z0-9._-]"), "_")).apply { writeText(text) }
            }.onFailure { log.e(it) { "Could not write $fileName for sharing" } }.getOrNull()
        } ?: return false
        return runCatching {
            val uri = androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_STREAM, uri)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                .apply { clipData = ClipData.newRawUri(title, uri) }
            context.startActivity(Intent.createChooser(send, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION))
            log.i { "Shared $fileName (${file.length()} bytes)" }
        }.onFailure { log.e(it) { "Could not share $fileName" } }.isSuccess
    }

    override fun showMessage(text: String) {
        if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
            Toast.makeText(context, text, Toast.LENGTH_LONG).show()
        } else {
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                Toast.makeText(context, text, Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun copyToClipboard(label: String, text: String) {
        (context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager)?.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    override suspend fun loadImage(path: String): ImageBitmap? = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        try {
            // Floor plans are often phone photos; decode near screen size, not at full resolution.
            val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
            android.graphics.BitmapFactory.decodeFile(path, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= 2048) sample *= 2
            val options = android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }
            android.graphics.BitmapFactory.decodeFile(path, options)?.asImageBitmap()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }
    }

    override fun openUrl(url: String) {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            .onFailure { log.w(it) { "No app could open ${url.toUri().host ?: "the link"}" } }
    }

    override fun deleteOwnedFile(path: String) {
        runCatching {
            val owned = File(context.filesDir, "survey_floorplans").canonicalFile
            val file = File(path).canonicalFile
            if (file.parentFile == owned) file.delete()
        }.onFailure { log.w(it) { "Could not delete $path" } }
    }
}
