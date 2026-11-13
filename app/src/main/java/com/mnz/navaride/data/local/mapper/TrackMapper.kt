package com.mnz.navaride.data.local.mapper

import com.mnz.navaride.data.local.entity.TrackEntity
import com.mnz.navaride.domain.model.AvailabilityState
import com.mnz.navaride.domain.model.SourceType
import com.mnz.navaride.domain.model.Track

fun TrackEntity.toDomain(): Track {
    return Track(
        id = id,
        contentUri = contentUri,
        sourceId = sourceId,
        sourceType = try { SourceType.valueOf(sourceType) } catch (_: Exception) { SourceType.OTHER },
        displayName = displayName,
        title = title,
        artist = artist,
        album = album,
        albumArtist = albumArtist,
        genre = genre,
        year = year,
        trackNumber = trackNumber,
        discNumber = discNumber,
        durationMs = durationMs,
        mimeType = mimeType,
        sizeBytes = sizeBytes,
        modifiedAt = modifiedAt,
        albumArtCacheKey = albumArtCacheKey,
        isFavorite = isFavorite,
        playCount = playCount,
        lastPlayedAt = lastPlayedAt,
        replayGainTrackDb = replayGainTrackDb,
        replayGainAlbumDb = replayGainAlbumDb,
        availabilityState = try { AvailabilityState.valueOf(availabilityState) } catch (_: Exception) { AvailabilityState.AVAILABLE },
        folderPath = folderPath
    )
}

fun Track.toEntity(): TrackEntity {
    return TrackEntity(
        id = id,
        contentUri = contentUri,
        sourceId = sourceId,
        sourceType = sourceType.name,
        displayName = displayName,
        title = title,
        artist = artist,
        album = album,
        albumArtist = albumArtist,
        genre = genre,
        year = year,
        trackNumber = trackNumber,
        discNumber = discNumber,
        durationMs = durationMs,
        mimeType = mimeType,
        sizeBytes = sizeBytes,
        modifiedAt = modifiedAt,
        albumArtCacheKey = albumArtCacheKey,
        isFavorite = isFavorite,
        playCount = playCount,
        lastPlayedAt = lastPlayedAt,
        replayGainTrackDb = replayGainTrackDb,
        replayGainAlbumDb = replayGainAlbumDb,
        availabilityState = availabilityState.name,
        folderPath = folderPath
    )
}

