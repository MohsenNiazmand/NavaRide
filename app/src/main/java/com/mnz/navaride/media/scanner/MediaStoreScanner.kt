package com.mnz.navaride.media.scanner

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.storage.StorageManager
import android.os.storage.StorageVolume
import android.provider.MediaStore
import androidx.room.withTransaction
import com.mnz.navaride.app.AppSettings
import com.mnz.navaride.core.log.BtLog
import com.mnz.navaride.data.local.database.NavaRideDatabase
import com.mnz.navaride.data.local.entity.TrackEntity
import com.mnz.navaride.domain.model.SourceType
import com.mnz.navaride.media.artwork.ArtworkLoader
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

/**
 * Pure evaluation of whether a scan should run based on generation counter, elapsed time, and force flag.
 */
fun shouldRunScan(
    now: Long,
    lastScanAt: Long,
    lastGeneration: Long,
    currentGeneration: Long,
    force: Boolean,
    minIntervalMs: Long = 6 * 3600 * 1000L // 6 hours
): Boolean {
    if (force) return true
    if (lastScanAt <= 0L) return true
    if (currentGeneration >= 0L && lastGeneration >= 0L) {
        if (currentGeneration != lastGeneration) return true
        return (now - lastScanAt) >= minIntervalMs
    }
    return (now - lastScanAt) >= minIntervalMs
}

/**
 * Pure evaluation of whether the heavy storage tree indexer should run.
 */
fun shouldRunIndexer(
    now: Long,
    lastIndexerAt: Long,
    force: Boolean,
    indexerIntervalMs: Long = 24 * 3600 * 1000L // 24 hours
): Boolean {
    if (force) return true
    if (lastIndexerAt <= 0L) return true
    return (now - lastIndexerAt) >= indexerIntervalMs
}

class MediaStoreScanner(
    private val context: Context,
    private val database: NavaRideDatabase
) {
    private val trackDao = database.trackDao()

    private val _scanProgress = MutableStateFlow(ScanProgress())
    val scanProgress: StateFlow<ScanProgress> = _scanProgress.asStateFlow()

    private val storageRoot: String by lazy {
        @Suppress("DEPRECATION")
        android.os.Environment.getExternalStorageDirectory().path
    }

    private val indexer = MediaFileIndexer(context)
    private val scanMutex = Mutex()

    /**
     * Indexes any unindexed audio files, then syncs MediaStore into Room.
     * Returns 0 immediately if a scan is already running.
     */
    suspend fun scanMediaStore(sourceId: String = "internal_storage", force: Boolean = false): Int {
        val appSettings = AppSettings(context)
        val currentGen = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                MediaStore.getGeneration(context, MediaStore.VOLUME_EXTERNAL)
            } catch (_: Throwable) { -1L }
        } else -1L

        val now = System.currentTimeMillis()
        val lastScanAt = appSettings.lastFullScanAt
        val lastGen = appSettings.lastScanGeneration

        if (!shouldRunScan(now, lastScanAt, lastGen, currentGen, force)) {
            BtLog.i("Scan skipped: generation unchanged ($currentGen), lastScan ${(now - lastScanAt) / 1000}s ago")
            return 0
        }

        if (!scanMutex.tryLock()) return 0
        try {
            var count = syncFromMediaStore(sourceId, keepScanning = true)
            appSettings.lastFullScanAt = System.currentTimeMillis()
            appSettings.lastScanGeneration = currentGen

            val runIndexer = shouldRunIndexer(now, appSettings.lastIndexerAt, force)
            if (runIndexer) {
                _scanProgress.update { it.copy(isScanning = true, isIndexing = true) }
                val indexed = try {
                    indexer.indexNewFiles()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    0 // Indexing is best effort.
                }
                appSettings.lastIndexerAt = System.currentTimeMillis()
                if (indexed > 0) {
                    count = syncFromMediaStore(sourceId, keepScanning = false)
                    appSettings.lastFullScanAt = System.currentTimeMillis()
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        appSettings.lastScanGeneration = try {
                            MediaStore.getGeneration(context, MediaStore.VOLUME_EXTERNAL)
                        } catch (_: Throwable) { currentGen }
                    }
                }
            }
            _scanProgress.update { it.copy(isScanning = false, isIndexing = false) }
            return count
        } finally {
            _scanProgress.update { it.copy(isScanning = false, isIndexing = false) }
            scanMutex.unlock()
        }
    }

    private suspend fun syncFromMediaStore(
        sourceId: String,
        keepScanning: Boolean = false
    ): Int = withContext(Dispatchers.IO) {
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

        val mountedVolumes = queryMountedStorageVolumes(context, storageRoot)
        val collections: List<Uri> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val volumeNames = try {
                MediaStore.getExternalVolumeNames(context).ifEmpty { setOf(MediaStore.VOLUME_EXTERNAL) }
            } catch (_: Throwable) {
                setOf(MediaStore.VOLUME_EXTERNAL)
            }
            (setOf(MediaStore.VOLUME_EXTERNAL) + volumeNames).map { MediaStore.Audio.Media.getContentUri(it) }.distinct()
        } else {
            listOf(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI)
        }

        @Suppress("DEPRECATION")
        val projectionList = mutableListOf(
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
            MediaStore.Audio.Media.DATA
        ).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Audio.Media.RELATIVE_PATH)
                add(MediaStore.Audio.Media.VOLUME_NAME)
            }
        }
        val projection = projectionList.toTypedArray()

        // Some head unit MediaProviders leave IS_MUSIC = 0 for USB audio files; accept audio/* too
        // while excluding system ringtones/notifications/alarms.
        val selection = "(${MediaStore.Audio.Media.IS_MUSIC} != 0 OR ${MediaStore.Audio.Media.MIME_TYPE} LIKE 'audio/%') " +
            "AND ${MediaStore.Audio.Media.IS_RINGTONE} = 0 " +
            "AND ${MediaStore.Audio.Media.IS_ALARM} = 0 " +
            "AND ${MediaStore.Audio.Media.IS_NOTIFICATION} = 0"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"

        val foundTracksByUri = LinkedHashMap<String, TrackEntity>()

        try {
            var count = 0
            for (collection in collections) {
                currentCoroutineContext().ensureActive()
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
                    @Suppress("DEPRECATION")
                    val dataColumn = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
                    val relativePathColumn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
                    } else -1
                    val volumeNameColumn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        cursor.getColumnIndex(MediaStore.Audio.Media.VOLUME_NAME)
                    } else -1

                    while (cursor.moveToNext()) {
                        currentCoroutineContext().ensureActive()
                        val id = cursor.getLong(idColumn)
                        val dataPath = if (dataColumn >= 0) cursor.getString(dataColumn) else null
                        if (dataPath != null && (dataPath.startsWith("/system/") || dataPath.startsWith("/product/"))) {
                            continue
                        }
                        val relativePath = if (relativePathColumn >= 0) cursor.getString(relativePathColumn) else null
                        val volumeName = if (volumeNameColumn >= 0) cursor.getString(volumeNameColumn) else null

                        val displayName = cursor.getString(displayNameColumn)
                            ?: dataPath?.substringAfterLast('/')
                            ?: ""
                        val title = cursor.getString(titleColumn)?.takeIf { it.isNotBlank() }
                            ?: displayName.substringBeforeLast('.')
                        val artist = cursor.getString(artistColumn) ?: "<unknown>"
                        val album = cursor.getString(albumColumn) ?: "<unknown>"
                        val duration = cursor.getLong(durationColumn)
                        val mimeType = cursor.getString(mimeTypeColumn) ?: "audio/*"
                        val size = cursor.getLong(sizeColumn)
                        val dateModified = cursor.getLong(dateModifiedColumn)
                        val year = cursor.getInt(yearColumn).takeIf { it > 0 }
                        val trackNumber = cursor.getInt(trackColumn).takeIf { it > 0 }

                        val resolvedFolder = resolveTrackFolderAndSource(
                            dataPath = dataPath,
                            relativePath = relativePath,
                            volumeName = volumeName,
                            primaryStorageRoot = storageRoot,
                            mountedVolumes = mountedVolumes
                        )

                        val contentUri = ContentUris.withAppendedId(
                            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                            id
                        ).toString()

                        if (foundTracksByUri.containsKey(contentUri)) continue

                        val cleanArtist = if (artist == "<unknown>") "" else artist
                        val cleanAlbum = if (album == "<unknown>") "" else album
                        val track = TrackEntity(
                            contentUri = contentUri,
                            sourceId = sourceId,
                            sourceType = resolvedFolder.sourceType.name,
                            displayName = displayName,
                            title = title,
                            artist = cleanArtist,
                            album = cleanAlbum,
                            albumArtist = "",
                            genre = "",
                            year = year,
                            trackNumber = trackNumber,
                            discNumber = null,
                            durationMs = duration,
                            mimeType = mimeType,
                            sizeBytes = size,
                            modifiedAt = dateModified,
                            albumArtCacheKey = ArtworkLoader.buildAlbumCacheKey(
                                artist = cleanArtist,
                                albumArtist = "",
                                album = cleanAlbum,
                                fallbackUri = contentUri
                            ),
                            folderPath = resolvedFolder.folderPath
                        )

                        foundTracksByUri[contentUri] = track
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
            }

            val foundTracks = foundTracksByUri.values.toList()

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
                        existing.folderPath != track.folderPath ||
                        existing.sourceType != track.sourceType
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
                    isScanning = keepScanning,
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

internal data class MountedStorageVolume(
    val rootPath: String,
    val volumeName: String?,
    val displayName: String,
    val isRemovable: Boolean
)

internal data class ResolvedFolderAndSource(
    val folderPath: String,
    val sourceType: SourceType
)

internal fun queryMountedStorageVolumes(context: Context, primaryStorageRoot: String): List<MountedStorageVolume> {
    val result = mutableListOf<MountedStorageVolume>()
    try {
        val sm = context.getSystemService(Context.STORAGE_SERVICE) as? StorageManager ?: return emptyList()
        for (vol in sm.storageVolumes) {
            val path = extractVolumePath(vol) ?: if (vol.isPrimary) primaryStorageRoot else null
            if (path.isNullOrBlank()) continue
            val cleanRoot = path.trimEnd('/')
            val uuid = try { vol.uuid } catch (_: Throwable) { null }
            val desc = try {
                vol.getDescription(context)?.trim()?.takeIf { it.isNotEmpty() }
            } catch (_: Throwable) {
                null
            } ?: uuid ?: cleanRoot.substringAfterLast('/')
            val removable = try { vol.isRemovable } catch (_: Throwable) { false }
            result.add(
                MountedStorageVolume(
                    rootPath = cleanRoot,
                    volumeName = uuid?.lowercase(),
                    displayName = desc,
                    isRemovable = removable
                )
            )
        }
    } catch (_: Throwable) {
        // Fallback when StorageManager is unavailable or restricted by OEM/test environment
    }
    return result.sortedByDescending { it.rootPath.length }
}

private fun extractVolumePath(volume: StorageVolume): String? {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        try {
            volume.directory?.path?.let { return it }
        } catch (_: Throwable) {
            // Fall through to reflection on getPath()
        }
    }
    return try {
        val getPath = volume.javaClass.getMethod("getPath")
        getPath.invoke(volume) as? String
    } catch (_: Throwable) {
        null
    }
}

/**
 * Resolves a human-friendly folder path and [SourceType] across Android versions and car head units.
 *
 * - Files on a removable USB drive / SD card in the drive's root get the USB drive's display name
 *   (e.g. `"KINGSTON"` or `"UDISK1"`) as their folder name so they appear under the flash drive's
 *   name in the Folders tab instead of merging into an anonymous root.
 * - Files inside subfolders on a USB drive get `"<DriveName>/<Subfolder>"`.
 * - Files on internal storage fall back between `DATA` and `RELATIVE_PATH` so head units that leave
 *   `RELATIVE_PATH` blank still show all folders accurately.
 */
internal fun resolveTrackFolderAndSource(
    dataPath: String?,
    relativePath: String?,
    volumeName: String? = null,
    primaryStorageRoot: String,
    mountedVolumes: List<MountedStorageVolume> = emptyList()
): ResolvedFolderAndSource {
    val cleanPrimary = primaryStorageRoot.trimEnd('/')
    val normalizedData = dataPath?.replace('\\', '/')?.trim()
    val normalizedRel = relativePath?.replace('\\', '/')?.trim()?.trim('/')
        ?.takeIf { it.isNotEmpty() && it != "." }

    // 1. Check against known StorageManager volumes first (longest rootPath match)
    if (!normalizedData.isNullOrEmpty() && normalizedData.startsWith("/")) {
        val dirPath = normalizedData.substringBeforeLast('/', "")
        val matchedVol = mountedVolumes
            .sortedByDescending { it.rootPath.length }
            .firstOrNull { vol ->
                dirPath == vol.rootPath || dirPath.startsWith("${vol.rootPath}/")
            }

        if (matchedVol != null) {
            val relInVol = if (dirPath == matchedVol.rootPath) {
                ""
            } else {
                dirPath.removePrefix("${matchedVol.rootPath}/").trim('/')
            }.ifEmpty { normalizedRel ?: "" }

            return if (matchedVol.isRemovable) {
                val driveLabel = matchedVol.displayName.trim('/').ifEmpty {
                    matchedVol.rootPath.substringAfterLast('/')
                }
                val folder = if (relInVol.isEmpty()) driveLabel else "$driveLabel/$relInVol"
                ResolvedFolderAndSource(folder, SourceType.USB)
            } else {
                ResolvedFolderAndSource(relInVol, SourceType.INTERNAL)
            }
        }

        // 2. Check if dataPath is on primary internal storage (/storage/emulated/0, /storage/emulated/10, /sdcard)
        val primaryPrefixMatch = when {
            dirPath == cleanPrimary -> ""
            dirPath.startsWith("$cleanPrimary/") -> dirPath.removePrefix("$cleanPrimary/")
            dirPath.matches(Regex("^/storage/emulated/\\d+$")) -> ""
            dirPath.matches(Regex("^/storage/emulated/\\d+/.*")) ->
                dirPath.replaceFirst(Regex("^/storage/emulated/\\d+/"), "")
            dirPath == "/sdcard" -> ""
            dirPath.startsWith("/sdcard/") -> dirPath.removePrefix("/sdcard/")
            else -> null
        }
        if (primaryPrefixMatch != null) {
            val folder = primaryPrefixMatch.trim('/').ifEmpty { normalizedRel ?: "" }
            return ResolvedFolderAndSource(folder, SourceType.INTERNAL)
        }

        // 3. Detect removable / USB mount paths common on Android & Car Head Units:
        //    e.g. /storage/1234-5678/..., /storage/udisk1/..., /mnt/media_rw/1234-5678/...,
        //    /mnt/usb_storage/USB_DISK0/udisk0/..., /mnt/usb/sda1/...
        val usbMount = parseRemovableMountPath(dirPath, mountedVolumes, volumeName)
        if (usbMount != null) {
            val (driveLabel, relInUsb) = usbMount
            val effectiveRel = relInUsb.ifEmpty { normalizedRel ?: "" }
            val folder = if (effectiveRel.isEmpty()) driveLabel else "$driveLabel/$effectiveRel"
            return ResolvedFolderAndSource(folder, SourceType.USB)
        }

        // Fallback for any other absolute path
        val fallbackFolder = dirPath.trim('/')
        return ResolvedFolderAndSource(fallbackFolder, SourceType.INTERNAL)
    }

    // 4. When DATA is unavailable, use VOLUME_NAME + RELATIVE_PATH
    val isExternalVolume = !volumeName.isNullOrBlank() &&
        !volumeName.equals("external_primary", ignoreCase = true) &&
        !volumeName.equals("external", ignoreCase = true) &&
        !volumeName.equals("internal", ignoreCase = true)

    if (isExternalVolume) {
        val matchedVol = mountedVolumes.firstOrNull {
            it.volumeName.equals(volumeName, ignoreCase = true)
        }
        val driveLabel = (matchedVol?.displayName ?: volumeName!!).trim('/')
        val folder = if (normalizedRel.isNullOrEmpty()) driveLabel else "$driveLabel/$normalizedRel"
        return ResolvedFolderAndSource(folder, SourceType.USB)
    }

    return ResolvedFolderAndSource(normalizedRel ?: "", SourceType.INTERNAL)
}

/**
 * Extracts `(driveDisplayName, relativePathInsideDrive)` from common Android & Head Unit USB paths.
 */
private fun parseRemovableMountPath(
    dirPath: String,
    mountedVolumes: List<MountedStorageVolume>,
    volumeName: String?
): Pair<String, String>? {
    val segments = dirPath.trim('/').split('/').filter { it.isNotEmpty() }
    if (segments.isEmpty()) return null

    // Determine how many leading segments form the mount root:
    // - /storage/<volId>/... -> 2 segments ("storage", "<volId>")
    // - /mnt/media_rw/<volId>/... -> 3 segments ("mnt", "media_rw", "<volId>")
    // - /mnt/usb_storage/<disk>/<part>/... -> 4 segments if 4th looks like udisk/part, else 3
    // - /mnt/usb/<volId>/... -> 3 segments
    // - /mnt/<usb_or_udisk>/... -> 2 segments
    val mountDepth = when {
        segments.size >= 2 && segments[0] == "storage" &&
            segments[1] != "emulated" && segments[1] != "self" -> 2
        segments.size >= 3 && segments[0] == "mnt" &&
            (segments[1] == "media_rw" || segments[1] == "usb" || segments[1] == "runtime") -> 3
        segments.size >= 4 && segments[0] == "mnt" && segments[1] == "usb_storage" &&
            segments[3].lowercase().let { it.startsWith("udisk") || it.startsWith("sd") || it.startsWith("usb") } -> 4
        segments.size >= 3 && segments[0] == "mnt" && segments[1] == "usb_storage" -> 3
        segments.size >= 2 && segments[0] == "mnt" &&
            segments[1].lowercase().let { it.contains("usb") || it.contains("udisk") || it.contains("extsd") } -> 2
        else -> return null
    }

    val rawVolId = segments[mountDepth - 1]
    val matchedVol = mountedVolumes.firstOrNull {
        it.volumeName.equals(rawVolId, ignoreCase = true) ||
            it.volumeName.equals(volumeName, ignoreCase = true) ||
            it.rootPath.endsWith("/$rawVolId", ignoreCase = true)
    }
    val driveLabel = matchedVol?.displayName?.takeIf { it.isNotBlank() } ?: rawVolId
    val relativeInside = segments.drop(mountDepth).joinToString("/")
    return driveLabel to relativeInside
}

/**
 * Turns the MediaStore folder value into a path relative to the storage root.
 * Accepts a RELATIVE_PATH ("Music/Pop/") or a full DATA path ("/storage/emulated/0/Music/Pop/a.mp3").
 */
internal fun folderPathFrom(
    raw: String?,
    storageRoot: String,
    relativePath: String? = null,
    volumeName: String? = null
): String {
    if (raw.isNullOrBlank() && relativePath.isNullOrBlank() && volumeName.isNullOrBlank()) return ""
    val isFullPath = raw?.startsWith("/") == true
    return resolveTrackFolderAndSource(
        dataPath = if (isFullPath) raw else null,
        relativePath = if (isFullPath) relativePath else (raw ?: relativePath),
        volumeName = volumeName,
        primaryStorageRoot = storageRoot
    ).folderPath
}
