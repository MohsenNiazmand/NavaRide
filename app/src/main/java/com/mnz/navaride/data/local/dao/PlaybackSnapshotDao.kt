package com.mnz.navaride.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.mnz.navaride.playback.persistence.PlaybackSnapshotEntity

@Dao
interface PlaybackSnapshotDao {

    @Query("SELECT * FROM playback_snapshot WHERE id = 1 LIMIT 1")
    fun getSnapshot(): PlaybackSnapshotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun saveSnapshot(snapshot: PlaybackSnapshotEntity): Long

    @Query("UPDATE playback_snapshot SET positionMs = :positionMs, updatedAt = :timestamp WHERE id = 1")
    fun updatePosition(positionMs: Long, timestamp: Long): Int
}

