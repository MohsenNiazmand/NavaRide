package com.mnz.navaride.domain.model

data class Track(
    val id: Long,
    val contentUri: String,
    val sourceId: String,
    val sourceType: SourceType,
    val displayName: String,
    val title: String,
    val artist: String,
    val album: String,
    val albumArtist: String,
    val genre: String,
    val year: Int?,
    val trackNumber: Int?,
    val discNumber: Int?,
    val durationMs: Long,
    val mimeType: String,
    val sizeBytes: Long,
    val modifiedAt: Long,
    val albumArtCacheKey: String?,
    val isFavorite: Boolean = false,
    val playCount: Int = 0,
    val lastPlayedAt: Long? = null,
    val replayGainTrackDb: Float? = null,
    val replayGainAlbumDb: Float? = null,
    val availabilityState: AvailabilityState = AvailabilityState.AVAILABLE,
    val folderPath: String = ""
) {
    /** Cached lowercase search haystack to avoid repeated String.lowercase() allocations per keystroke. */
    val searchKey: String by lazy(LazyThreadSafetyMode.NONE) {
        "$title\n$artist\n$album\n$displayName".lowercase()
    }
}

enum class SourceType { INTERNAL, USB, BLUETOOTH, REMOTE, OTHER }
enum class AvailabilityState { AVAILABLE, UNAVAILABLE, UNKNOWN }
