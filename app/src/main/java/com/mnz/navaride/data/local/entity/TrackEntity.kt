package com.mnz.navaride.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "tracks",
    indices = [
        Index(value = ["sourceId", "contentUri"], unique = true),
        Index(value = ["isFavorite"])
    ]
)
data class TrackEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val contentUri: String,
    val sourceId: String,
    val sourceType: String,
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
    val availabilityState: String = "AVAILABLE",
    /** Folder relative to the storage root, e.g. "Music/Pop"; empty for the root itself. */
    @ColumnInfo(defaultValue = "")
    val folderPath: String = ""
)

