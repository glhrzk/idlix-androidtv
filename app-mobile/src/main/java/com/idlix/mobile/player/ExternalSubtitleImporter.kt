package com.idlix.mobile.player

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Log
import com.idlix.data.model.SubtitleTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.IOException

object ExternalSubtitleImporter {

    const val MAX_SIZE_BYTES = 5L * 1024L * 1024L

    private const val TAG = "ExternalSubtitleImporter"
    private const val BUFFER_SIZE = 8 * 1024
    private const val SUBTITLE_DIR = "external-subtitles"

    enum class ImportError {
        TOO_LARGE,
        UNSUPPORTED_FORMAT,
        UNREADABLE,
        INVALID_CONTENT
    }

    sealed interface ImportResult {
        data class Success(val track: SubtitleTrack, val file: File) : ImportResult
        data class Failure(val error: ImportError) : ImportResult
    }

    fun isSupportedExtension(fileName: String): Boolean {
        val lower = fileName.lowercase()
        return lower.endsWith(".srt") || lower.endsWith(".vtt")
    }

    fun sanitizeFileName(fileName: String): String {
        val cleaned = fileName.map { ch ->
            if (ch.isLetterOrDigit() || ch == '.' || ch == '-' || ch == '_') ch else '_'
        }.joinToString("").trim('.', '_')
        return cleaned.take(64).ifBlank { "subtitle" }
    }

    fun guessLanguage(fileName: String): String {
        val lower = fileName.lowercase()
        return when {
            "ind" in lower -> "id"
            "eng" in lower -> "en"
            else -> "und"
        }
    }

    fun looksLikeText(sample: ByteArray, length: Int): Boolean {
        for (i in 0 until length) {
            if (sample[i] == 0.toByte()) return false
        }
        return true
    }

    suspend fun import(context: Context, uri: Uri): ImportResult = withContext(Dispatchers.IO) {
        val displayName = readDisplayName(context, uri) ?: uri.lastPathSegment ?: "subtitle.srt"
        if (!isSupportedExtension(displayName)) {
            return@withContext ImportResult.Failure(ImportError.UNSUPPORTED_FORMAT)
        }

        try {
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { descriptor ->
                if (descriptor.length > MAX_SIZE_BYTES) {
                    return@withContext ImportResult.Failure(ImportError.TOO_LARGE)
                }
            }
        } catch (_: Exception) {
        }

        val input = try {
            context.contentResolver.openInputStream(uri)
        } catch (_: Exception) {
            null
        } ?: return@withContext ImportResult.Failure(ImportError.UNREADABLE)

        val dir = File(context.filesDir, SUBTITLE_DIR).apply { mkdirs() }
        val baseName = sanitizeFileName(displayName.substringBeforeLast('.'))
        val extension = displayName.substringAfterLast('.', "srt").lowercase()
        val target = File(dir, "${baseName}-${System.currentTimeMillis()}.$extension")

        var totalBytes = 0L
        try {
            input.use { source ->
                target.outputStream().use { sink ->
                    val buffer = ByteArray(BUFFER_SIZE)
                    var firstChunk = true
                    while (true) {
                        val read = source.read(buffer)
                        if (read < 0) break
                        if (firstChunk) {
                            firstChunk = false
                            if (!looksLikeText(buffer, read)) {
                                target.delete()
                                return@withContext ImportResult.Failure(ImportError.INVALID_CONTENT)
                            }
                        }
                        totalBytes += read
                        if (totalBytes > MAX_SIZE_BYTES) {
                            return@withContext ImportResult.Failure(ImportError.TOO_LARGE)
                        }
                        sink.write(buffer, 0, read)
                    }
                }
            }
        } catch (_: IOException) {
            target.delete()
            return@withContext ImportResult.Failure(ImportError.UNREADABLE)
        } finally {
            if (totalBytes > MAX_SIZE_BYTES) {
                target.delete()
            }
        }

        if (totalBytes == 0L) {
            target.delete()
            return@withContext ImportResult.Failure(ImportError.INVALID_CONTENT)
        }

        val label = displayName.substringBeforeLast('.').ifBlank { displayName }
        ImportResult.Success(
            track = SubtitleTrack(
                lang = guessLanguage(displayName),
                label = label,
                path = Uri.fromFile(target).toString()
            ),
            file = target
        )
    }

    suspend fun saveToVideos(context: Context, file: File): Boolean = withContext(Dispatchers.IO) {
        if (!file.exists() || !isSupportedExtension(file.name)) return@withContext false
        val mimeType = if (file.name.lowercase().endsWith(".srt")) {
            "application/x-subrip"
        } else {
            "text/vtt"
        }
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, file.name)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, "Videos")
            }
        }
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
            MediaStore.Files.getContentUri("external")
        }
        try {
            val destination = context.contentResolver.insert(collection, values) ?: return@withContext false
            try {
                context.contentResolver.openOutputStream(destination)?.use { sink ->
                    FileInputStream(file).use { source ->
                        source.copyTo(sink)
                    }
                } ?: run {
                    context.contentResolver.delete(destination, null, null)
                    return@withContext false
                }
                true
            } catch (_: Exception) {
                context.contentResolver.delete(destination, null, null)
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save subtitle to Videos: ${e.message}")
            false
        }
    }

    private fun readDisplayName(context: Context, uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    cursor.getString(0)?.takeIf { it.isNotBlank() }
                } else {
                    null
                }
            }
        } catch (_: Exception) {
            null
        }
    }
}
