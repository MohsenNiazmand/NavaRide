package com.mnz.navaride.data.local.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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
    version = 6,
    exportSchema = true
)
abstract class NavaRideDatabase : RoomDatabase() {
    abstract fun trackDao(): TrackDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun playbackSnapshotDao(): PlaybackSnapshotDao

    companion object {
        const val DATABASE_NAME = "navaride_music.db"

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE playback_snapshot ADD COLUMN wasPlayingIntent INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE playback_snapshot ADD COLUMN intentUpdatedAt INTEGER NOT NULL DEFAULT 0")
            }
        }
    }
}
