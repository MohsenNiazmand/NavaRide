package com.mnz.navaride.playback.persistence

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "playback_queue_items")
data class PlaybackQueueItemEntity(
    @PrimaryKey
    val queueIndex: Int,
    val trackUri: String,
    val sourceId: String = "internal_storage"
)
