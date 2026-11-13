package com.mnz.navaride

import com.mnz.navaride.data.local.entity.TrackEntity
import com.mnz.navaride.data.local.mapper.toDomain
import com.mnz.navaride.data.local.mapper.toEntity
import com.mnz.navaride.domain.model.AvailabilityState
import com.mnz.navaride.domain.model.SourceType
import com.mnz.navaride.domain.model.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RoomTrackMapperTest {

    @Test
    fun `map TrackEntity with Persian metadata to domain and back`() {
        val entity = TrackEntity(
            id = 101L,
            contentUri = "content://media/external/audio/media/101",
            sourceId = "internal_storage",
            sourceType = "INTERNAL",
            displayName = "ترانه بهاری.mp3",
            title = "ترانه بهاری",
            artist = "خواننده سنتی",
            album = "آلبوم پاییز",
            albumArtist = "هنرمند اصلی",
            genre = "سنتی",
            year = 1402,
            trackNumber = 1,
            discNumber = null,
            durationMs = 210000L,
            mimeType = "audio/mpeg",
            sizeBytes = 5000000L,
            modifiedAt = 1690000000L,
            albumArtCacheKey = null,
            isFavorite = true,
            playCount = 5,
            lastPlayedAt = 1695000000L,
            replayGainTrackDb = -1.2f,
            replayGainAlbumDb = -0.8f,
            availabilityState = "AVAILABLE"
        )

        val domain = entity.toDomain()
        assertEquals(101L, domain.id)
        assertEquals("ترانه بهاری", domain.title)
        assertEquals("خواننده سنتی", domain.artist)
        assertEquals("آلبوم پاییز", domain.album)
        assertEquals(SourceType.INTERNAL, domain.sourceType)
        assertTrue(domain.isFavorite)
        assertEquals(AvailabilityState.AVAILABLE, domain.availabilityState)

        val backToEntity = domain.toEntity()
        assertEquals(entity, backToEntity)
    }

    @Test
    fun `domain model fallback on unknown enum values`() {
        val entity = TrackEntity(
            id = 2L,
            contentUri = "content://media/2",
            sourceId = "usb_1",
            sourceType = "NON_EXISTENT_SOURCE",
            displayName = "song.flac",
            title = "FLAC Song",
            artist = "Artist",
            album = "Album",
            albumArtist = "",
            genre = "",
            year = null,
            trackNumber = null,
            discNumber = null,
            durationMs = 180000L,
            mimeType = "audio/flac",
            sizeBytes = 25000000L,
            modifiedAt = 1680000000L,
            albumArtCacheKey = null,
            availabilityState = "SOME_FUTURE_STATE"
        )

        val domain = entity.toDomain()
        assertEquals(SourceType.OTHER, domain.sourceType)
        assertEquals(AvailabilityState.AVAILABLE, domain.availabilityState)
    }
}

