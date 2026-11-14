package com.mnz.navaride.media.scanner

import android.content.Context
import android.media.MediaScannerConnection
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.resume

/**
 * Makes the system MediaStore aware of audio files that were copied to storage without being
 * indexed (adb push, emulator drag-and-drop, file managers), so a library scan finds them.
 */
class MediaFileIndexer(private val context: Context) {

    /** Asks the system media scanner to index audio files that MediaStore does not know yet. */
    suspend fun indexNewFiles(): Int = withContext(Dispatchers.IO) {
        val primaryRoot = Environment.getExternalStorageDirectory()
        val roots = buildList {
            if (primaryRoot != null && primaryRoot.canRead()) add(primaryRoot)
            val primaryPath = primaryRoot?.path ?: "/storage/emulated/0"
            queryMountedStorageVolumes(context, primaryPath)
                .map { File(it.rootPath) }
                .filter { it.exists() && it.canRead() }
                .forEach { add(it) }
        }.distinctBy { it.canonicalPathOrAbsolute() }

        if (roots.isEmpty()) return@withContext 0
        val candidates = roots.flatMap { findAudioFiles(it) }.distinct()
        val unindexed = findUnindexed(candidates, knownPaths())
        if (unindexed.isEmpty()) return@withContext 0
        withTimeoutOrNull(SCAN_TIMEOUT_MS) { scanFiles(unindexed) }
        unindexed.size
    }

    private fun File.canonicalPathOrAbsolute(): String =
        try { canonicalPath } catch (_: Exception) { absolutePath }

    private fun findAudioFiles(root: File): List<String> =
        root.walk()
            .maxDepth(MAX_DEPTH)
            .onEnter { dir -> dir == root || !(dir.name.startsWith(".") || dir.name == "Android") }
            .filter { it.isFile && it.extension.lowercase() in AUDIO_EXTENSIONS }
            .map { it.absolutePath }
            .toList()

    @Suppress("DEPRECATION")
    private fun knownPaths(): Set<String> {
        val known = HashSet<String>()
        try {
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                arrayOf(MediaStore.Audio.Media.DATA),
                null, null, null
            )?.use { cursor ->
                while (cursor.moveToNext()) cursor.getString(0)?.let { known.add(it) }
            }
        } catch (_: Exception) {
            // Without the known set every candidate is scanned, which is only slower.
        }
        return known
    }

    private suspend fun scanFiles(paths: List<String>) = suspendCancellableCoroutine<Unit> { cont ->
        val remaining = AtomicInteger(paths.size)
        MediaScannerConnection.scanFile(context, paths.toTypedArray(), null) { _, _ ->
            if (remaining.decrementAndGet() == 0 && cont.isActive) cont.resume(Unit)
        }
    }

    companion object {
        private const val MAX_DEPTH = 8
        private const val SCAN_TIMEOUT_MS = 20_000L
        val AUDIO_EXTENSIONS = setOf("mp3", "m4a", "aac", "flac", "wav", "ogg", "opus", "oga", "mka")

        /** Candidate paths that MediaStore has not indexed yet. */
        fun findUnindexed(candidates: List<String>, known: Set<String>): List<String> =
            candidates.filter { it !in known }
    }
}
