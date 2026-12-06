package com.mnz.navaride.media.artwork

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.util.LruCache
import android.util.Size
import com.mnz.navaride.core.perf.PerfMonitor
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

/** Loads and caches album artwork for a track URI. Returns null when none exists. */
object ArtworkLoader {
    private val cache = object : LruCache<String, Bitmap>(
        (Runtime.getRuntime().maxMemory() / 16).toInt().coerceAtLeast(2 * 1024 * 1024)
    ) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }
    private val missing = java.util.Collections.synchronizedSet(HashSet<String>())
    private val limiter = Semaphore(2)

    /** Largest power of two that keeps both sides at least [target] pixels. */
    fun calculateSampleSize(width: Int, height: Int, target: Int): Int {
        var sample = 1
        if (width <= 0 || height <= 0 || target <= 0) return sample
        while (width / (sample * 2) >= target && height / (sample * 2) >= target) sample *= 2
        return sample
    }

    /** Cached bitmap, if already loaded. Never touches storage, so it is safe on the main thread. */
    fun peek(uriString: String, sizePx: Int): Bitmap? = cache.get("$uriString#$sizePx")

    suspend fun load(context: Context, uriString: String, sizePx: Int): Bitmap? {
        val key = "$uriString#$sizePx"
        cache.get(key)?.let { return it }
        if (missing.contains(key)) return null
        val startMs = if (PerfMonitor.enabled.value) SystemClock.elapsedRealtime() else 0L
        val bitmap = limiter.withPermit { loadBlocking(context.applicationContext, uriString, sizePx) }
        if (startMs > 0L) {
            PerfMonitor.recordTiming(
                "artwork_load",
                SystemClock.elapsedRealtime() - startMs,
                "size=${sizePx} hit=${bitmap != null}"
            )
        }
        if (bitmap != null) cache.put(key, bitmap) else missing.add(key)
        return bitmap
    }

    private fun loadBlocking(context: Context, uriString: String, sizePx: Int): Bitmap? {
        val uri = Uri.parse(uriString)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                return context.contentResolver.loadThumbnail(uri, Size(sizePx, sizePx), null)
            } catch (_: Exception) {
                // Fall through to embedded picture lookup.
            }
        }
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val bytes = retriever.embeddedPicture ?: return null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            val options = BitmapFactory.Options().apply {
                inSampleSize = calculateSampleSize(bounds.outWidth, bounds.outHeight, sizePx)
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
        } catch (_: Exception) {
            null
        } finally {
            try { retriever.release() } catch (_: Exception) {}
        }
    }
}
