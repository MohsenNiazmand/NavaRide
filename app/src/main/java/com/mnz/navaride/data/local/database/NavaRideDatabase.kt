package com.mnz.navaride.data.local.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.mnz.navaride.data.local.dao.PlaylistDao
import com.mnz.navaride.data.local.dao.TrackDao
import com.mnz.navaride.data.local.entity.FolderRuleEntity
import com.mnz.navaride.data.local.entity.PlaylistEntity
import com.mnz.navaride.data.local.entity.PlaylistTrackEntity
import com.mnz.navaride.data.local.entity.TrackEntity

@Database(
    entities = [
        TrackEntity::class,
        FolderRuleEntity::class,
        PlaylistEntity::class,
        PlaylistTrackEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class NavaRideDatabase : RoomDatabase() {
    abstract fun trackDao(): TrackDao
    abstract fun playlistDao(): PlaylistDao

    companion object {
        const val DATABASE_NAME = "navaride_music.db"
    }
}
