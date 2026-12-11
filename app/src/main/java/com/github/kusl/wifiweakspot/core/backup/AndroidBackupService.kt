package com.github.kusl.wifiweakspot.core.backup

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.net.toUri
import android.provider.DocumentsContract
import com.github.kusl.wifiweakspot.core.database.dao.RestoredMap
import com.github.kusl.wifiweakspot.core.database.dao.WifiWeakspotDao
import com.github.kusl.wifiweakspot.core.database.entities.toEntity
import com.github.kusl.wifiweakspot.core.database.entities.toRoomReading
import com.github.kusl.wifiweakspot.core.log.Logger
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class AndroidBackupService(
    private val context: Context,
    private val dao: WifiWeakspotDao
) : BackupService {
    private val log = Logger("Backup")
    private val mutex = Mutex()

    override suspend fun prepareExport(): PreparedBackup {
        var temporary: File? = null
        try {
            return withContext(Dispatchers.IO) {
                mutex.withLock {
                    pruneStaleTemporaryFiles()
                    val images = mutableMapOf<String, File>()
                    val snapshot = dao.snapshotForBackup()
                    val points = snapshot.points.groupBy { it.projectId }
                    val owned = File(context.filesDir, "survey_floorplans").canonicalFile
                    val projects = snapshot.projects.map { project ->
                        val entries = project.floorImages().mapValues { (_, path) ->
                            val file = File(path).canonicalFile
                            require(file.parentFile == owned && file.isFile) { "Floor plan unavailable" }
                            "images/${images.size}.bin".also { images[it] = file }
                        }
                        project.backup(points[project.id].orEmpty(), entries[1]).copy(additionalFloorEntries = entries - 1)
                    }
                    val roomReadings = snapshot.roomReadings.map { it.toRoomReading() }
                    val archive = BackupArchive(
                        archiveId = UUID.randomUUID().toString(), createdAt = System.currentTimeMillis(),
                        projects = projects, roomReadings = roomReadings
                    )
                    val file = File.createTempFile("backup-", ".zip", context.cacheDir)
                    temporary = file
                    file.outputStream().use { BackupZip.write(it, archive, images) }
                    log.i { "Prepared backup ${archive.archiveId}: ${projects.size} maps, ${images.size} images, ${roomReadings.size} readings, ${file.length()} bytes" }
                    Export(file)
                }
            }
        } catch (failure: Exception) {
            log.e(failure) { "Could not prepare a backup" }
            temporary?.delete()
            throw failure
        }
    }

    override suspend fun discardExportDestination(destination: String) {
        val uri = destination.toUri()
        // The system create-document picker never overwrites an existing file.
        withContext(NonCancellable + Dispatchers.IO) {
            if (DocumentsContract.isDocumentUri(context, uri)) {
                runCatching { DocumentsContract.deleteDocument(context.contentResolver, uri) }
                    .onFailure { log.w(it) { "Could not delete the unfinished backup file" } }
            }
        }
    }


    private fun pruneStaleTemporaryFiles() {
        runCatching {
            val cutoff = System.currentTimeMillis() - 24L * 60 * 60 * 1000
            context.cacheDir.listFiles { file ->
                file.lastModified() < cutoff &&
                    ((file.name.startsWith("backup-") && file.name.endsWith(".zip")) || file.name.startsWith("restore-"))
            }?.forEach { if (it.isDirectory) it.deleteRecursively() else it.delete() }
        }.onFailure { log.w(it) { "Could not prune stale temporary backup files" } }
    }

    private inner class Export(private val file: File) : PreparedBackup {
        override suspend fun writeTo(destination: String) {
            var written = false
            try {
                withContext(Dispatchers.IO) {
                    val uri = destination.toUri()
                    context.contentResolver.openOutputStream(uri, "wt")?.use { output ->
                        file.inputStream().use { it.copyTo(output) }
                    } ?: error("Backup destination unavailable")
                    written = true
                }
            } catch (failure: Exception) {
                if (!written) discardExportDestination(destination)
                throw failure
            }
        }

        override fun discard() { file.delete() }
    }

    override suspend fun restoreFrom(source: String): RestoreResult = withContext(Dispatchers.IO) {
        mutex.withLock {
            pruneStaleTemporaryFiles()
            log.i { "Restoring from $source" }
            val staging = File(context.cacheDir, "restore-${UUID.randomUUID()}").apply { check(mkdirs()) }
            val ownedImages = mutableListOf<File>()
            var committed = false
            try {
                val decoded = context.contentResolver.openInputStream(source.toUri())?.use {
                    BackupZip.read(it, staging)
                } ?: error("Backup source unavailable")
                val archive = decoded.archive
                if (dao.isArchiveRestored(archive.archiveId)) {
                    log.i { "Archive ${archive.archiveId} was restored before; nothing to do" }
                    return@withLock RestoreResult.AlreadyRestored
                }
                decoded.images.values.forEach { file ->
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(file.absolutePath, bounds)
                    require(bounds.outWidth > 0 && bounds.outHeight > 0) { "Invalid floor plan" }
                    require(bounds.outWidth.toLong() * bounds.outHeight <= 100_000_000) { "Floor plan too large" }
                }
                val folder = File(context.filesDir, "survey_floorplans").apply { check(isDirectory || mkdirs()) }
                val paths = decoded.images.mapValues { (_, staged) ->
                    val file = File(folder, "restored-${UUID.randomUUID()}.bin")
                    ownedImages += file
                    staged.copyTo(file)
                    file.absolutePath
                }
                // NonCancellable keeps cancellation from deleting files after a successful commit.
                currentCoroutineContext().ensureActive()
                val maps = archive.projects.map { project ->
                    val restored = project.toEntity(project.imageEntry?.let(paths::getValue))
                    val floors = project.additionalFloorEntries.mapValues { paths.getValue(it.value) }
                    RestoredMap(restored.withFloorImages(restored.floorImages() + floors), project.points.map { it.toEntity(0) })
                }
                val restored = withContext(NonCancellable) {
                    dao.restoreArchive(archive.archiveId, maps, archive.roomReadings.map { it.toEntity() }).also { committed = it }
                }
                if (!restored) return@withLock RestoreResult.AlreadyRestored
                RestoreResult.Restored
            } catch (failure: Exception) {
                log.e(failure) { "Restore failed; nothing was changed" }
                throw failure
            } finally {
                if (!committed) ownedImages.forEach { it.delete() }
                staging.deleteRecursively()
            }
        }
    }
}
