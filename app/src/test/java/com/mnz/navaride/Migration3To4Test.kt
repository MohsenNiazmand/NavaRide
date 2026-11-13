package com.mnz.navaride

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.mnz.navaride.data.local.database.NavaRideDatabase
import com.mnz.navaride.data.local.entity.TrackEntity
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class Migration3To4Test {

    private lateinit var database: NavaRideDatabase

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            NavaRideDatabase::class.java
        ).allowMainThreadQueries().build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `migration 3 to 4 deduplicates duplicate sourceId and contentUri keeping favorite and highest playCount`() {
        val trackDao = database.trackDao()

        val track1 = TrackEntity(
            id = 1L,
            contentUri = "content://media/external/audio/media/100",
            sourceId = "internal_storage",
            sourceType = "INTERNAL",
            displayName = "song.mp3",
            title = "Song 1 (Old)",
            artist = "Artist",
            album = "Album",
            albumArtist = "",
            genre = "",
            year = 2024,
            trackNumber = 1,
            discNumber = null,
            durationMs = 180000L,
            mimeType = "audio/mpeg",
            sizeBytes = 4000000L,
            modifiedAt = 1000L,
            albumArtCacheKey = null,
            isFavorite = false,
            playCount = 1
        )

        val track2Favorite = TrackEntity(
            id = 2L,
            contentUri = "content://media/external/audio/media/100",
            sourceId = "internal_storage",
            sourceType = "INTERNAL",
            displayName = "song.mp3",
            title = "Song 1 (Favorite)",
            artist = "Artist",
            album = "Album",
            albumArtist = "",
            genre = "",
            year = 2024,
            trackNumber = 1,
            discNumber = null,
            durationMs = 180000L,
            mimeType = "audio/mpeg",
            sizeBytes = 4000000L,
            modifiedAt = 1000L,
            albumArtCacheKey = null,
            isFavorite = true,
            playCount = 10
        )

        trackDao.insertTrack(track1)
        trackDao.insertTrack(track2Favorite)

        // Run migration logic manually on database
        val openHelper = database.openHelper
        val db = openHelper.writableDatabase
        NavaRideDatabase.MIGRATION_3_4.migrate(db)

        val remainingTracks = trackDao.getTracksBySourceId("internal_storage")
        assertEquals(1, remainingTracks.size)
        assertTrue(remainingTracks[0].isFavorite)
        assertEquals(10, remainingTracks[0].playCount)
    }
}
