package com.aday.app.data.local

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import com.aday.app.model.MediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

data class StoredMediaResult(
    val filePath: String,
    val durationMs: Long
)

class MediaStorageManager(private val context: Context) {

    private fun mediaSubDir(type: MediaType): File {
        val folder = when (type) {
            MediaType.IMAGE -> "images"
            MediaType.VIDEO -> "videos"
            MediaType.AUDIO -> "audio"
        }
        return File(context.filesDir, "media/$folder").apply { mkdirs() }
    }

    private fun captureCacheDir(): File {
        return File(context.cacheDir, "capture").apply { mkdirs() }
    }

    fun createTempCaptureFile(prefix: String, extension: String): File {
        val name = "${prefix}_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.$extension"
        return File(captureCacheDir(), name)
    }

    fun getUriForFile(file: File): Uri {
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    fun createAudioOutputFile(): File {
        val name = "aud_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.m4a"
        return File(mediaSubDir(MediaType.AUDIO), name)
    }

    suspend fun importFromUri(uri: Uri, type: MediaType): StoredMediaResult? = withContext(Dispatchers.IO) {
        val extension = resolveExtension(uri, type)
        val target = createMediaTargetFile(type, extension)
        val copied = context.contentResolver.openInputStream(uri)?.use { input ->
            target.outputStream().use { output ->
                input.copyTo(output)
            }
            true
        } ?: false

        if (!copied || !target.exists() || target.length() == 0L) {
            target.delete()
            return@withContext null
        }

        val durationMs = if (type == MediaType.VIDEO || type == MediaType.AUDIO) {
            extractDurationMs(target.absolutePath)
        } else {
            0L
        }
        StoredMediaResult(filePath = target.absolutePath, durationMs = durationMs)
    }

    suspend fun importCapturedFile(sourceFile: File, type: MediaType): StoredMediaResult? = withContext(Dispatchers.IO) {
        if (!sourceFile.exists() || sourceFile.length() == 0L) {
            sourceFile.delete()
            return@withContext null
        }
        val extension = sourceFile.extension.ifBlank { defaultExtension(type) }
        val target = createMediaTargetFile(type, extension)
        sourceFile.inputStream().use { input ->
            target.outputStream().use { output ->
                input.copyTo(output)
            }
        }
        sourceFile.delete()

        val durationMs = if (type == MediaType.VIDEO || type == MediaType.AUDIO) {
            extractDurationMs(target.absolutePath)
        } else {
            0L
        }
        StoredMediaResult(filePath = target.absolutePath, durationMs = durationMs)
    }

    suspend fun extractDurationMs(filePath: String): Long = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(filePath)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } catch (_: Exception) {
            0L
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
    }

    fun deleteFile(filePath: String) {
        runCatching {
            val file = File(filePath)
            if (file.exists()) {
                file.delete()
            }
        }
    }

    private fun createMediaTargetFile(type: MediaType, extension: String): File {
        val prefix = when (type) {
            MediaType.IMAGE -> "img"
            MediaType.VIDEO -> "vid"
            MediaType.AUDIO -> "aud"
        }
        val name = "${prefix}_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.$extension"
        return File(mediaSubDir(type), name)
    }

    private fun resolveExtension(uri: Uri, type: MediaType): String {
        val mime = context.contentResolver.getType(uri)
        val fromMime = mime?.let { MimeTypeMap.getSingleton().getExtensionFromMimeType(it) }
        if (!fromMime.isNullOrBlank()) return fromMime
        return defaultExtension(type)
    }

    private fun defaultExtension(type: MediaType): String = when (type) {
        MediaType.IMAGE -> "jpg"
        MediaType.VIDEO -> "mp4"
        MediaType.AUDIO -> "m4a"
    }
}
