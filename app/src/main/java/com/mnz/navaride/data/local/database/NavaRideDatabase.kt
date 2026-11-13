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
import com.mnz.navaride.playback.persistence.PlaybackSnapshotEntity

@Database(
    entities = [
        TrackEntity::class,
        FolderRuleEntity::class,
        PlaylistEntity::class,
        PlaylistTrackEntity::class,
        PlaybackSnapshotEntity::class
    ],
    version = 4,
    exportSchema = true
)
abstract class NavaRideDatabase : RoomDatabase() {
    abstract fun trackDao(): TrackDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun playbackSnapshotDao(): PlaybackSnapshotDao

    companion object {
        const val DATABASE_NAME = "navaride_music.db"

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    DELETE FROM tracks WHERE id NOT IN (
                        SELECT id FROM (
                            SELECT id, ROW_NUMBER() OVER (
                                PARTITION BY sourceId, contentUri
                                ORDER BY isFavorite DESC, playCount DESC, id ASC
                            ) as row_num FROM tracks
                        ) WHERE row_num = 1
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_tracks_sourceId_contentUri` ON `tracks` (`sourceId`, `contentUri`)"
                )
            }
        }
    }
}
