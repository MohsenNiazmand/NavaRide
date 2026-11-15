package com.mnz.navaride.playback.persistence

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "playback_snapshot")
data class PlaybackSnapshotEntity(
    @PrimaryKey
    val id: Int = 1,
    val currentTrackUri: String? = null,
    val positionMs: Long = 0L,
    val currentIndex: Int = 0,
    val queueUrisJson: String = "[]",
    val shuffleEnabled: Boolean = false,
    val repeatMode: String = "OFF",
    val appVolume: Float = 1.0f,
    val lastSourceId: String = "internal_storage",
    val updatedAt: Long = System.currentTimeMillis(),
    val wasPlayingIntent: Boolean = false,
    val intentUpdatedAt: Long = System.currentTimeMillis()
)

