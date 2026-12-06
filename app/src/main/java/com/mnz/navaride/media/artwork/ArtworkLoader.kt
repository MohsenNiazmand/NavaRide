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
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

/** Loads and caches album artwork for a track URI (RAM + disk cache). Returns null when none exists. */
object ArtworkLoader {
    private const val DISK_CACHE_DIR = "artwork"
    private const val MAX_DISK_CACHE_BYTES = 50L * 1024L * 1024L
    private const val PRUNE_EVERY_N_WRITES = 40

    private val cache = object : LruCache<String, Bitmap>(
        (Runtime.getRuntime().maxMemory() / 10)
            .toInt()
            .coerceIn(4 * 1024 * 1024, 24 * 1024 * 1024)
    ) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }
    private val missing = java.util.Collections.synchronizedSet(HashSet<String>())
    private val limiter = Semaphore(2)
    private val diskWrites = AtomicInteger(0)

    /**
     * Builds a stable album-level cache key so all tracks in the same album share one decoded
     * bitmap and disk cache entry instead of decoding embedded art 12 times per album.
     */
    fun buildAlbumCacheKey(
        artist: String?,
        albumArtist: String?,
        album: String?,
        fallbackUri: String
    ): String {
        val cleanAlbum = album?.trim().orEmpty()
        if (cleanAlbum.isEmpty() || cleanAlbum.equals("<unknown>", ignoreCase = true)) {
            return fallbackUri
        }
        val primaryArtist = albumArtist?.trim().orEmpty()
            .ifEmpty { artist?.trim().orEmpty() }
            .let { if (it.equals("<unknown>", ignoreCase = true)) "" else it }
        return "album:${primaryArtist.lowercase()}|${cleanAlbum.lowercase()}"
    }

    /** Largest power of two that keeps both sides at least [target] pixels. */
    fun calculateSampleSize(width: Int, height: Int, target: Int): Int {
        var sample = 1
        if (width <= 0 || height <= 0 || target <= 0) return sample
        while (width / (sample * 2) >= target && height / (sample * 2) >= target) sample *= 2
        return sample
    }

    /** Cached bitmap, if already loaded. Never touches storage, so it is safe on the main thread. */
    fun peek(cacheKey: String, sizePx: Int): Bitmap? = cache.get("$cacheKey#$sizePx")

    suspend fun load(
        context: Context,
        uriString: String,
        sizePx: Int,
        cacheKey: String = uriString,
        preferRgb565: Boolean = false
    ): Bitmap? {
        val memKey = "$cacheKey#$sizePx"
        cache.get(memKey)?.let { return it }
        if (missing.contains(cacheKey)) return null
        val startMs = if (PerfMonitor.enabled.value) SystemClock.elapsedRealtime() else 0L
        val appCtx = context.applicationContext
        val bitmap = limiter.withPermit {
            // Re-check caches after acquiring permit
            cache.get(memKey)?.let { return@withPermit it }
            if (missing.contains(cacheKey)) return@withPermit null

            val useDiskCache = sizePx <= 256
            if (useDiskCache) {
                val diskResult = readFromDiskCache(appCtx, cacheKey, sizePx, preferRgb565)
                if (diskResult === DiskMissMarker.MISSING) {
                    missing.add(cacheKey)
                    return@withPermit null
                }
                if (diskResult is Bitmap) {
                    return@withPermit diskResult
                }
            }

            val loaded = loadBlocking(appCtx, uriString, sizePx, preferRgb565)
            if (useDiskCache) {
                writeToDiskCache(appCtx, cacheKey, loaded)
            }
            loaded
        }
        if (startMs > 0L) {
            PerfMonitor.recordTiming(
                "artwork_load",
                SystemClock.elapsedRealtime() - startMs,
                "size=${sizePx} hit=${bitmap != null}"
            )
        }
        if (bitmap != null) cache.put(memKey, bitmap) else missing.add(cacheKey)
        return bitmap
    }

    private object DiskMissMarker {
        val MISSING = Any()
    }

    private fun cacheDir(context: Context): File = File(context.cacheDir, DISK_CACHE_DIR)

    private fun hashKey(key: String): String {
        val md = MessageDigest.getInstance("SHA-1")
        val bytes = md.digest(key.toByteArray(Charsets.UTF_8))
        val chars = CharArray(bytes.size * 2)
        val hex = "0123456789abcdef"
        for (i in bytes.indices) {
            val v = bytes[i].toInt() and 0xFF
            chars[i * 2] = hex[v ushr 4]
            chars[i * 2 + 1] = hex[v and 0x0F]
        }
        return String(chars)
    }

    private fun readFromDiskCache(
        context: Context,
        cacheKey: String,
        sizePx: Int,
        preferRgb565: Boolean
    ): Any? {
        return runCatching {
            val dir = cacheDir(context)
            val hash = hashKey(cacheKey)
            val noneFile = File(dir, "$hash.none")
            if (noneFile.exists()) return DiskMissMarker.MISSING
            val imgFile = File(dir, "$hash.jpg")
            if (!imgFile.exists()) return null
            imgFile.setLastModified(System.currentTimeMillis())
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(imgFile.absolutePath, bounds)
            val options = BitmapFactory.Options().apply {
                inSampleSize = calculateSampleSize(bounds.outWidth, bounds.outHeight, sizePx)
                inPreferredConfig = if (preferRgb565) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeFile(imgFile.absolutePath, options)
        }.getOrNull()
    }

    private fun writeToDiskCache(context: Context, cacheKey: String, bitmap: Bitmap?) {
        runCatching {
            val dir = cacheDir(context)
            if (!dir.exists()) dir.mkdirs()
            val hash = hashKey(cacheKey)
            if (bitmap == null) {
                File(dir, "$hash.none").createNewFile()
            } else {
                val imgFile = File(dir, "$hash.jpg")
                FileOutputStream(imgFile).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
                }
            }
            if (diskWrites.incrementAndGet() % PRUNE_EVERY_N_WRITES == 0) {
                pruneDiskCache(dir)
            }
        }
    }

    private fun pruneDiskCache(dir: File) {
        val files = dir.listFiles() ?: return
        var total = files.sumOf { it.length() }
        if (total <= MAX_DISK_CACHE_BYTES) return
        val sorted = files.sortedBy { it.lastModified() }
        val target = (MAX_DISK_CACHE_BYTES * 8L) / 10L
        for (file in sorted) {
            if (total <= target) break
            val len = file.length()
            if (file.delete()) total -= len
        }
    }

    private fun loadBlocking(
        context: Context,
        uriString: String,
        sizePx: Int,
        preferRgb565: Boolean
    ): Bitmap? {
        val uri = Uri.parse(uriString)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val thumb = context.contentResolver.loadThumbnail(uri, Size(sizePx, sizePx), null)
                if (preferRgb565 && thumb.config != Bitmap.Config.RGB_565) {
                    val converted = thumb.copy(Bitmap.Config.RGB_565, false)
                    if (converted != null) {
                        thumb.recycle()
                        return converted
                    }
                }
                return thumb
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
