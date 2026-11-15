package com.mnz.navaride.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.mnz.navaride.playback.persistence.PlaybackQueueItemEntity
import com.mnz.navaride.playback.persistence.PlaybackSnapshotEntity

@Dao
interface PlaybackSnapshotDao {

    @Query("SELECT * FROM playback_snapshot WHERE id = 1 LIMIT 1")
    fun getSnapshot(): PlaybackSnapshotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun saveSnapshot(snapshot: PlaybackSnapshotEntity): Long

    @Query("UPDATE playback_snapshot SET positionMs = :positionMs, updatedAt = :timestamp, intentUpdatedAt = CASE WHEN wasPlayingIntent = 1 THEN :timestamp ELSE intentUpdatedAt END WHERE id = 1")
    fun updatePosition(positionMs: Long, timestamp: Long): Int

    @Query("UPDATE playback_snapshot SET wasPlayingIntent = :intent, intentUpdatedAt = :timestamp WHERE id = 1")
    fun updatePlaybackIntent(intent: Boolean, timestamp: Long): Int

    @Query("SELECT * FROM playback_queue_items ORDER BY queueIndex ASC")
    fun getQueueItems(): List<PlaybackQueueItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertQueueItems(items: List<PlaybackQueueItemEntity>)

    @Query("DELETE FROM playback_queue_items")
    fun clearQueueItems()

    @Transaction
    fun saveSnapshotWithQueue(snapshot: PlaybackSnapshotEntity, queueItems: List<PlaybackQueueItemEntity>) {
        saveSnapshot(snapshot)
        clearQueueItems()
        if (queueItems.isNotEmpty()) {
            insertQueueItems(queueItems)
        }
    }
}
