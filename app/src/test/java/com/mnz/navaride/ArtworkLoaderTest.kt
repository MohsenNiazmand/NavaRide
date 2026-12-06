package com.mnz.navaride

import androidx.compose.ui.graphics.Color
import com.mnz.navaride.media.artwork.ArtworkLoader
import com.mnz.navaride.ui.components.computeNowPlayingTopColor
import com.mnz.navaride.ui.components.computeStatusBarColor
import com.mnz.navaride.ui.components.shouldLoadArtwork
import com.mnz.navaride.ui.components.shouldUseLightStatusBarIcons
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ArtworkLoaderTest {
    @Test fun smallImageIsNotDownsampled() = assertEquals(1, ArtworkLoader.calculateSampleSize(200, 200, 256))
    @Test fun largeImageIsDownsampledToPowerOfTwo() = assertEquals(8, ArtworkLoader.calculateSampleSize(3000, 3000, 256))
    @Test fun invalidSizeFallsBackToOne() = assertEquals(1, ArtworkLoader.calculateSampleSize(0, 0, 256))

    @Test
    fun albumCacheKeySharesKeyAcrossTracksInSameAlbum() {
        val k1 = ArtworkLoader.buildAlbumCacheKey("Artist", "", "Greatest Hits", "content://1")
        val k2 = ArtworkLoader.buildAlbumCacheKey("artist ", "", " greatest hits ", "content://2")
        assertEquals(k1, k2)
        assertTrue(k1.startsWith("album:"))
    }

    @Test
    fun albumCacheKeyFallsBackToUriWhenAlbumBlankOrUnknown() {
        assertEquals("content://1", ArtworkLoader.buildAlbumCacheKey("Artist", "", "", "content://1"))
        assertEquals("content://2", ArtworkLoader.buildAlbumCacheKey("Artist", "", "<unknown>", "content://2"))
    }

    @Test
    fun shouldLoadArtworkWhenNewTrackUriHasNoCachedBitmap() {
        assertTrue(shouldLoadArtwork("content://media/external/audio/media/2", hasBitmapForCurrentKey = false, loadEnabled = true))
        assertFalse(shouldLoadArtwork("content://media/external/audio/media/2", hasBitmapForCurrentKey = true, loadEnabled = true))
        assertFalse(shouldLoadArtwork("content://media/external/audio/media/2", hasBitmapForCurrentKey = false, loadEnabled = false))
        assertFalse(shouldLoadArtwork(null, hasBitmapForCurrentKey = false, loadEnabled = true))
        assertFalse(shouldLoadArtwork("", hasBitmapForCurrentKey = false, loadEnabled = true))
    }

    @Test
    fun statusBarColorMatchesNowPlayingTopGlowOrThemeBackground() {
        val darkThemeBg = Color(0xFF080F20)
        val orangeAccent = Color(0xFFFF6D00)
        val homeTop = computeStatusBarColor(
            isNowPlayingTab = true,
            themeBackground = darkThemeBg,
            nowPlayingAccent = orangeAccent
        )
        val libraryTop = computeStatusBarColor(
            isNowPlayingTab = false,
            themeBackground = darkThemeBg,
            nowPlayingAccent = orangeAccent
        )
        assertEquals(computeNowPlayingTopColor(darkThemeBg, orangeAccent), homeTop)
        assertNotEquals(darkThemeBg, homeTop)
        assertEquals(darkThemeBg, libraryTop)
        assertFalse(shouldUseLightStatusBarIcons(homeTop))
        assertTrue(shouldUseLightStatusBarIcons(Color(0xFFF6F8FC)))
    }
}
