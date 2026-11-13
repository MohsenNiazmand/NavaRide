package com.mnz.navaride.media.scanner

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.room.withTransaction
import com.mnz.navaride.data.local.database.NavaRideDatabase
import com.mnz.navaride.data.local.entity.TrackEntity
import com.mnz.navaride.domain.model.SourceType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext

class MediaStoreScanner(
    private val context: Context,
    private val database: NavaRideDatabase
) {
    private val trackDao = database.trackDao()

    private val _scanProgress = MutableStateFlow(ScanProgress())
    val scanProgress: StateFlow<ScanProgress> = _scanProgress.asStateFlow()

    // RELATIVE_PATH (e.g. "Music/Pop/") exists from Android 10; older versions expose the full path
    @Suppress("DEPRECATION")
    private val folderColumnName: String =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) MediaStore.Audio.Media.RELATIVE_PATH
        else MediaStore.Audio.Media.DATA

    private val storageRoot: String by lazy {
        @Suppress("DEPRECATION")
        android.os.Environment.getExternalStorageDirectory().path
    }

    private fun toFolderPath(raw: String?): String = folderPathFrom(raw, storageRoot)

    private val indexer = MediaFileIndexer(context)
    private val scanMutex = Mutex()

    /**
     * Indexes any unindexed audio files, then syncs MediaStore into Room.
     * Returns 0 immediately if a scan is already running.
     */
    suspend fun scanMediaStore(sourceId: String = "internal_storage"): Int {
        if (!scanMutex.tryLock()) return 0
        try {
            // Songs MediaStore already knows appear first. Looking for unindexed files walks the
            // storage tree, which is slow on weak head units, so it runs afterwards.
            var count = syncFromMediaStore(sourceId)
            _scanProgress.update { it.copy(isScanning = true, isIndexing = true) }
            val indexed = try {
                indexer.indexNewFiles()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                0 // Indexing is best effort.
            }
            if (indexed > 0) count = syncFromMediaStore(sourceId)
            _scanProgress.update { it.copy(isScanning = false, isIndexing = false) }
            return count
        } finally {
            scanMutex.unlock()
        }
    }

    private suspend fun syncFromMediaStore(sourceId: String): Int = withContext(Dispatchers.IO) {
        _scanProgress.update {
            it.copy(
                isScanning = true,
                sourceId = sourceId,
                scannedFilesCount = 0,
                totalFoundCount = 0,
                errorSummary = null,
                errorCode = null
            )
        }

        val collection: Uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.DATE_MODIFIED,
            MediaStore.Audio.Media.YEAR,
            MediaStore.Audio.Media.TRACK,
            folderColumnName
        )

        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"

        val foundTracks = mutableListOf<TrackEntity>()

        try {
            context.contentResolver.query(
                collection,
                projection,
                selection,
                null,
                sortOrder
            )?.use { cursor ->
                val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val displayNameColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
                val titleColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val mimeTypeColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
                val sizeColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                val dateModifiedColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_MODIFIED)
                val yearColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)
                val trackColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
                val folderColumn = cursor.getColumnIndexOrThrow(folderColumnName)

                var count = 0
                while (cursor.moveToNext()) {
                    currentCoroutineContext().ensureActive()
                    val id = cursor.getLong(idColumn)
                    val displayName = cursor.getString(displayNameColumn) ?: ""
                    val title = cursor.getString(titleColumn) ?: displayName
                    val artist = cursor.getString(artistColumn) ?: "<unknown>"
                    val album = cursor.getString(albumColumn) ?: "<unknown>"
                    val duration = cursor.getLong(durationColumn)
                    val mimeType = cursor.getString(mimeTypeColumn) ?: "audio/*"
                    val size = cursor.getLong(sizeColumn)
                    val dateModified = cursor.getLong(dateModifiedColumn)
                    val year = cursor.getInt(yearColumn).takeIf { it > 0 }
                    val trackNumber = cursor.getInt(trackColumn).takeIf { it > 0 }

                    val folderPath = toFolderPath(cursor.getString(folderColumn))

                    val contentUri = ContentUris.withAppendedId(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        id
                    ).toString()

                    val track = TrackEntity(
                        contentUri = contentUri,
                        sourceId = sourceId,
                        sourceType = SourceType.INTERNAL.name,
                        displayName = displayName,
                        title = title,
                        artist = if (artist == "<unknown>") "" else artist,
                        album = if (album == "<unknown>") "" else album,
                        albumArtist = "",
                        genre = "",
                        year = year,
                        trackNumber = trackNumber,
                        discNumber = null,
                        durationMs = duration,
                        mimeType = mimeType,
                        sizeBytes = size,
                        modifiedAt = dateModified,
                        albumArtCacheKey = null,
                        folderPath = folderPath
                    )

                    foundTracks.add(track)
                    count++

                    if (count % 250 == 0) {
                        _scanProgress.update {
                            it.copy(
                                scannedFilesCount = count,
                                totalFoundCount = count,
                                currentFileName = displayName
                            )
                        }
                    }
                }
            }

            // Batch sync with Room inside transaction
            database.withTransaction {
                val existingMap = trackDao.getTracksBySourceId(sourceId).associateBy { it.contentUri }
                val foundUriSet = foundTracks.map { it.contentUri }.toSet()

                val newTracks = foundTracks.filter { it.contentUri !in existingMap }
                val updatedTracks = foundTracks.mapNotNull { track ->
                    val existing = existingMap[track.contentUri]
                    if (existing != null && (
                        existing.modifiedAt != track.modifiedAt ||
                        existing.sizeBytes != track.sizeBytes ||
                        existing.folderPath != track.folderPath
                    )) {
                        track.copy(
                            id = existing.id,
                            isFavorite = existing.isFavorite,
                            playCount = existing.playCount,
                            lastPlayedAt = existing.lastPlayedAt
                        )
                    } else null
                }
                val missingUris = existingMap.keys - foundUriSet

                newTracks.chunked(500).forEach { chunk ->
                    currentCoroutineContext().ensureActive()
                    trackDao.insertTracksIgnore(chunk)
                }

                updatedTracks.chunked(500).forEach { chunk ->
                    currentCoroutineContext().ensureActive()
                    trackDao.updateTracks(chunk)
                }

                missingUris.toList().chunked(500).forEach { chunkUris ->
                    currentCoroutineContext().ensureActive()
                    trackDao.deleteTracksByUris(sourceId, chunkUris)
                }

                trackDao.purgeOrphanedPlaylistTracks()
            }

            _scanProgress.update {
                it.copy(
                    isScanning = false,
                    scannedFilesCount = foundTracks.size,
                    totalFoundCount = foundTracks.size,
                    currentFileName = ""
                )
            }
            foundTracks.size

        } catch (e: CancellationException) {
            _scanProgress.update {
                it.copy(
                    isScanning = false,
                    errorSummary = "Scan cancelled",
                    errorCode = ScanErrorCode.CANCELLED
                )
            }
            throw e
        } catch (e: SecurityException) {
            _scanProgress.update {
                it.copy(
                    isScanning = false,
                    errorSummary = e.localizedMessage ?: "Permission denied",
                    errorCode = ScanErrorCode.PERMISSION_DENIED
                )
            }
            0
        } catch (e: Exception) {
            _scanProgress.update {
                it.copy(
                    isScanning = false,
                    errorSummary = e.localizedMessage ?: "Scan error",
                    errorCode = ScanErrorCode.UNKNOWN_ERROR
                )
            }
            0
        }
    }
}

/**
 * Turns the MediaStore folder value into a path relative to the storage root.
 * Accepts a RELATIVE_PATH ("Music/Pop/") or a full DATA path ("/storage/emulated/0/Music/Pop/a.mp3").
 */
internal fun folderPathFrom(raw: String?, storageRoot: String): String {
    if (raw.isNullOrBlank()) return ""
    var value = raw
    if (value.startsWith("/")) {
        value = value.substringBeforeLast('/', "")           // drop the file name
        value = if (value == storageRoot) "" else value.removePrefix("$storageRoot/")
    }
    return value.trim('/')
}
