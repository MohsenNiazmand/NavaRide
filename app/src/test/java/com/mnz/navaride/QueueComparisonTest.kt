package com.mnz.navaride

import com.mnz.navaride.domain.model.AvailabilityState
import com.mnz.navaride.domain.model.SourceType
import com.mnz.navaride.domain.model.Track
import com.mnz.navaride.playback.controller.isSameQueue
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QueueComparisonTest {
    private fun track(uri: String) = Track(
        id = uri.hashCode().toLong(), contentUri = uri, sourceId = "s", sourceType = SourceType.INTERNAL,
        displayName = uri, title = uri, artist = "", album = "", albumArtist = "", genre = "",
        year = null, trackNumber = null, discNumber = null, durationMs = 0, mimeType = "audio/mpeg",
        sizeBytes = 0, modifiedAt = 0, albumArtCacheKey = null, availabilityState = AvailabilityState.AVAILABLE
    )

    @Test fun sameOrderIsSame() =
        assertTrue(isSameQueue(listOf("a", "b"), listOf(track("a"), track("b"))))

    @Test fun differentOrderIsDifferent() =
        assertFalse(isSameQueue(listOf("a", "b"), listOf(track("b"), track("a"))))

    @Test fun differentSizeIsDifferent() =
        assertFalse(isSameQueue(listOf("a"), listOf(track("a"), track("b"))))
}
