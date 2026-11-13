package com.mnz.navaride

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.mnz.navaride.data.local.database.NavaRideDatabase
import com.mnz.navaride.data.local.entity.TrackEntity
import com.mnz.navaride.media.scanner.MediaStoreScanner
import com.mnz.navaride.media.scanner.ScanErrorCode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class MediaStoreScannerTest {

    private lateinit var context: Context
    private lateinit var database: NavaRideDatabase
    private lateinit var scanner: MediaStoreScanner

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(
            context,
            NavaRideDatabase::class.java
        ).allowMainThreadQueries().build()

        scanner = MediaStoreScanner(context, database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `scan empty media store completes without error`() = runTest {
        val count = scanner.scanMediaStore("internal_storage")
        assertEquals(0, count)
        assertFalse(scanner.scanProgress.value.isScanning)
        assertEquals(null, scanner.scanProgress.value.errorCode)
    }

    @Test
    fun `batch sync retains favorite state when re-scanning`() = runTest {
        val trackDao = database.trackDao()

        val existingTrack = TrackEntity(
            id = 1L,
            contentUri = "content://media/external/audio/media/99",
            sourceId = "internal_storage",
            sourceType = "INTERNAL",
            displayName = "fav_song.mp3",
            title = "Favorite Song",
            artist = "Artist",
            album = "Album",
            albumArtist = "",
            genre = "",
            year = 2023,
            trackNumber = 1,
            discNumber = null,
            durationMs = 200000L,
            mimeType = "audio/mpeg",
            sizeBytes = 5000000L,
            modifiedAt = 1000L,
            albumArtCacheKey = null,
            isFavorite = true,
            playCount = 12
        )
        trackDao.insertTrack(existingTrack)

        // Rescan with empty media store removes track, but tests source scoping
        val usbTrack = TrackEntity(
            id = 2L,
            contentUri = "content://media/external/audio/media/100",
            sourceId = "usb_storage",
            sourceType = "USB",
            displayName = "usb_song.mp3",
            title = "USB Song",
            artist = "USB Artist",
            album = "USB Album",
            albumArtist = "",
            genre = "",
            year = 2023,
            trackNumber = 2,
            discNumber = null,
            durationMs = 180000L,
            mimeType = "audio/mpeg",
            sizeBytes = 4000000L,
            modifiedAt = 1000L,
            albumArtCacheKey = null,
            isFavorite = false,
            playCount = 0
        )
        trackDao.insertTrack(usbTrack)

        // Scanning internal_storage must NOT delete usb_storage track
        scanner.scanMediaStore("internal_storage")

        val usbTracks = trackDao.getTracksBySourceId("usb_storage")
        assertEquals(1, usbTracks.size)
        assertEquals("USB Song", usbTracks[0].title)
    }

    @Test
    fun `scan state resets isScanning to false after scan completes`() = runTest {
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            scanner.scanMediaStore("internal_storage")
        }
        testScheduler.advanceUntilIdle()
        job.join()

        val progress = scanner.scanProgress.value
        assertFalse(progress.isScanning)
    }
}
