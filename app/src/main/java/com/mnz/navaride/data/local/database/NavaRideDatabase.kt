package com.mnz.navaride.data.local.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.mnz.navaride.data.local.dao.TrackDao
import com.mnz.navaride.data.local.entity.FolderRuleEntity
import com.mnz.navaride.data.local.entity.TrackEntity

@Database(
    entities = [
        TrackEntity::class,
        FolderRuleEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class NavaRideDatabase : RoomDatabase() {
    abstract fun trackDao(): TrackDao

    companion object {
        const val DATABASE_NAME = "navaride_music.db"
    }
}

