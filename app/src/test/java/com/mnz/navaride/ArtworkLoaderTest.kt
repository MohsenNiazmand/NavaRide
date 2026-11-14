package com.mnz.navaride

import com.mnz.navaride.media.artwork.ArtworkLoader
import com.mnz.navaride.ui.components.shouldLoadArtwork
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ArtworkLoaderTest {
    @Test fun smallImageIsNotDownsampled() = assertEquals(1, ArtworkLoader.calculateSampleSize(200, 200, 256))
    @Test fun largeImageIsDownsampledToPowerOfTwo() = assertEquals(8, ArtworkLoader.calculateSampleSize(3000, 3000, 256))
    @Test fun invalidSizeFallsBackToOne() = assertEquals(1, ArtworkLoader.calculateSampleSize(0, 0, 256))

    @Test
    fun shouldLoadArtworkWhenNewTrackUriHasNoCachedBitmap() {
        assertTrue(shouldLoadArtwork("content://media/external/audio/media/2", hasBitmapForCurrentKey = false, loadEnabled = true))
        assertFalse(shouldLoadArtwork("content://media/external/audio/media/2", hasBitmapForCurrentKey = true, loadEnabled = true))
        assertFalse(shouldLoadArtwork("content://media/external/audio/media/2", hasBitmapForCurrentKey = false, loadEnabled = false))
        assertFalse(shouldLoadArtwork(null, hasBitmapForCurrentKey = false, loadEnabled = true))
        assertFalse(shouldLoadArtwork("", hasBitmapForCurrentKey = false, loadEnabled = true))
    }
}
