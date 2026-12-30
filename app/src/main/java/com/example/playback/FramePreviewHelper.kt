package com.example.playback

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Offline frame extraction for seekbar scrubbing previews and video screenshot capture.
 * Uses MediaMetadataRetriever off the main thread with a compact LRU cache.
 */
object FramePreviewHelper {

    private const val BUCKET_MS = 2_000L
    private const val PREVIEW_WIDTH = 240
    private val previewCache = object : LruCache<String, Bitmap>(24) {}

    fun clearCache() {
        previewCache.evictAll()
    }

    suspend fun getScrubFrame(
        context: Context,
        uriString: String,
        positionMs: Long,
        isLiteMode: Boolean,
    ): Bitmap? = withContext(Dispatchers.IO) {
        if (isLiteMode || !isLocalMediaUri(uriString)) return@withContext null
        val bucket = (positionMs.coerceAtLeast(0L) / BUCKET_MS) * BUCKET_MS
        val key = "${uriString.hashCode()}_$bucket"
        previewCache.get(key)?.takeIf { !it.isRecycled }?.let { return@withContext it }

        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, Uri.parse(uriString))
            val raw = retriever.getFrameAtTime(bucket * 1_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: return@withContext null
            val scale = PREVIEW_WIDTH.toFloat() / raw.width.coerceAtLeast(1).toFloat()
            val targetH = (raw.height * scale).toInt().coerceAtLeast(1)
            val scaled = if (raw.width > PREVIEW_WIDTH) {
                Bitmap.createScaledBitmap(raw, PREVIEW_WIDTH, targetH, true).also {
                    if (it !== raw) raw.recycle()
                }
            } else raw
            previewCache.put(key, scaled)
            scaled
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    suspend fun saveScreenshot(
        context: Context,
        uriString: String,
        title: String,
        positionMs: Long,
    ): Boolean = withContext(Dispatchers.IO) {
        if (!isLocalMediaUri(uriString)) return@withContext false
        val retriever = MediaMetadataRetriever()
        val frame: Bitmap? = try {
            retriever.setDataSource(context, Uri.parse(uriString))
            retriever.getFrameAtTime(positionMs.coerceAtLeast(0L) * 1_000L, MediaMetadataRetriever.OPTION_CLOSEST)
                ?: retriever.getFrameAtTime(positionMs.coerceAtLeast(0L) * 1_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
        if (frame == null) return@withContext false

        val safeTitle = title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(32).ifBlank { "frame" }
        val fileName = "VortexPlay_${safeTitle}_${positionMs / 1000L}s.png"

        return@withContext try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/VortexPlay")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return@withContext false
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    frame.compress(Bitmap.CompressFormat.PNG, 95, out)
                } ?: return@withContext false
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)
                true
            } else {
                val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "VortexPlay").apply { mkdirs() }
                val outFile = File(dir, fileName)
                FileOutputStream(outFile).use { out ->
                    frame.compress(Bitmap.CompressFormat.PNG, 95, out)
                }
                true
            }
        } catch (_: Exception) {
            false
        } finally {
            runCatching { frame.recycle() }
        }
    }
}
