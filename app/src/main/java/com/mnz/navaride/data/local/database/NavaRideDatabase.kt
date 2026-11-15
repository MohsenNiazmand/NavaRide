package com.mnz.navaride.data.local.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.mnz.navaride.data.local.dao.PlaybackSnapshotDao
import com.mnz.navaride.data.local.dao.PlaylistDao
import com.mnz.navaride.data.local.dao.TrackDao
import com.mnz.navaride.data.local.entity.FolderRuleEntity
import com.mnz.navaride.data.local.entity.PlaylistEntity
import com.mnz.navaride.data.local.entity.PlaylistTrackEntity
import com.mnz.navaride.data.local.entity.TrackEntity
import com.mnz.navaride.playback.persistence.PlaybackQueueItemEntity
import com.mnz.navaride.playback.persistence.PlaybackSnapshotEntity

@Database(
    entities = [
        TrackEntity::class,
        FolderRuleEntity::class,
        PlaylistEntity::class,
        PlaylistTrackEntity::class,
        PlaybackSnapshotEntity::class,
        PlaybackQueueItemEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class NavaRideDatabase : RoomDatabase() {
    abstract fun trackDao(): TrackDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun playbackSnapshotDao(): PlaybackSnapshotDao

    companion object {
        const val DATABASE_NAME = "navaride_music.db"
    }
}
