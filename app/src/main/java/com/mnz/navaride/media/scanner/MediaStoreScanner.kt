package com.mnz.navaride.media.scanner

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.mnz.navaride.data.local.dao.TrackDao
import com.mnz.navaride.data.local.entity.TrackEntity
import com.mnz.navaride.domain.model.SourceType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext

class MediaStoreScanner(
    private val context: Context,
    private val trackDao: TrackDao
) {
    private val _scanProgress = MutableStateFlow(ScanProgress())
    val scanProgress: StateFlow<ScanProgress> = _scanProgress.asStateFlow()

    suspend fun scanMediaStore(sourceId: String = "internal_storage"): Int = withContext(Dispatchers.IO) {
        _scanProgress.update {
            it.copy(
                isScanning = true,
                sourceId = sourceId,
                scannedFilesCount = 0,
                totalFoundCount = 0,
                errorSummary = null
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
            MediaStore.Audio.Media.TRACK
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

                var count = 0
                while (cursor.moveToNext()) {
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
                        albumArtCacheKey = null
                    )

                    foundTracks.add(track)
                    count++

                    if (count % 25 == 0) {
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

            // Batch sync with Room
            val existingUris = trackDao.getUrisBySourceId(sourceId).toSet()
            val newUris = foundTracks.map { it.contentUri }.toSet()
            for (uri in (existingUris - newUris)) {
                trackDao.deleteTrackByUri(uri)
            }
            for (track in foundTracks) {
                val existing = trackDao.getTrackByUriAndSource(track.sourceId, track.contentUri)
                if (existing == null) {
                    trackDao.insertTrack(track)
                } else {
                    trackDao.updateTrackMetadata(
                        id = existing.id,
                        title = track.title,
                        artist = track.artist,
                        album = track.album,
                        albumArtist = track.albumArtist,
                        genre = track.genre,
                        year = track.year,
                        trackNumber = track.trackNumber,
                        discNumber = track.discNumber,
                        durationMs = track.durationMs,
                        mimeType = track.mimeType,
                        sizeBytes = track.sizeBytes,
                        modifiedAt = track.modifiedAt,
                        albumArtCacheKey = track.albumArtCacheKey
                    )
                }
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
            _scanProgress.update { it.copy(isScanning = false, errorSummary = "Scan cancelled") }
            throw e
        } catch (e: Exception) {
            _scanProgress.update { it.copy(isScanning = false, errorSummary = e.localizedMessage) }
            0
        }
    }
}

