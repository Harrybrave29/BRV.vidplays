package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import com.example.model.VideoItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

class VideoMetadataLoader(private val context: Context) {

    private val thumbDir: File by lazy {
        File(context.cacheDir, "video_thumbs").apply { mkdirs() }
    }

    suspend fun loadVideoItem(uri: Uri): VideoItem = withContext(Dispatchers.IO) {
        val uriString = uri.toString()
        val id = hashUri(uriString)
        var title = queryDisplayName(uri) ?: "Video ${id.take(5).uppercase()}"
        // Strip extension for cleaner media card title
        title = title.substringBeforeLast('.').ifBlank { title }
        val sizeBytes = queryFileSize(uri)

        var durationMs = 0L
        var width = 0
        var height = 0
        var thumbnailPath: String? = null

        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                ?.toIntOrNull() ?: 0
            height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                ?.toIntOrNull() ?: 0

            val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
                ?.toIntOrNull() ?: 0
            if (rotation == 90 || rotation == 270) {
                val tmp = width
                width = height
                height = tmp
            }

            // Pick a meaningful frame ~15% in (clamped 0.5s..10s) so black fade-ins don't ruin thumbnails
            val frameTimeUs = if (durationMs > 1200L) {
                ((durationMs * 0.15f).toLong().coerceIn(500L, 10_000L)) * 1000L
            } else {
                0L
            }

            val rawFrame = extractScaledFrame(retriever, frameTimeUs)
                ?: extractScaledFrame(retriever, 0L)

            if (rawFrame != null) {
                val outFile = File(thumbDir, "$id.jpg")
                FileOutputStream(outFile).use { stream ->
                    rawFrame.compress(Bitmap.CompressFormat.JPEG, 84, stream)
                }
                rawFrame.recycle()
                thumbnailPath = outFile.absolutePath
            }
        } catch (_: Throwable) {
            // Gracefully leave thumbnailPath null if codec/source rejects metadata probing
        } finally {
            runCatching { retriever.release() }
        }

        VideoItem(
            id = id,
            uriString = uriString,
            title = title,
            durationMs = durationMs,
            width = width,
            height = height,
            sizeBytes = sizeBytes,
            lastPositionMs = 0L,
            thumbnailPath = thumbnailPath
        )
    }

    fun deleteThumbnail(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching { File(path).delete() }
    }

    private fun extractScaledFrame(retriever: MediaMetadataRetriever, timeUs: Long): Bitmap? {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                retriever.getScaledFrameAtTime(
                    timeUs,
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                    480,
                    270
                )
            } else {
                val full = retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?: return@runCatching null
                val targetW = 480
                val targetH = ((full.height.toFloat() / full.width.coerceAtLeast(1)) * targetW)
                    .toInt()
                    .coerceIn(120, 480)
                val scaled = Bitmap.createScaledBitmap(full, targetW, targetH, true)
                if (scaled !== full) full.recycle()
                scaled
            }
        }.getOrNull()
    }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
        }.getOrNull()
    }

    private fun queryFileSize(uri: Uri): Long {
        return runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (idx >= 0) cursor.getLong(idx) else 0L
                } else 0L
            } ?: 0L
        }.getOrDefault(0L)
    }

    private fun hashUri(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }.take(16)
    }
}
