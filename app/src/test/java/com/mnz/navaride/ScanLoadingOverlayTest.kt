package com.mnz.navaride

import com.mnz.navaride.ui.components.isPlayerTrackLoaded
import com.mnz.navaride.ui.components.shouldShowInitialScanOverlay
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScanLoadingOverlayTest {

    @Test
    fun `overlay shows when scanning is active and no tracks loaded in player and db is empty`() {
        // App just installed and scan begins: empty DB, empty player -> overlay must show
        assertTrue(
            shouldShowInitialScanOverlay(
                isScanning = true,
                hasTracksInDb = false,
                playerHasTrack = false
            )
        )
    }

    @Test
    fun `overlay is skipped when database already has tracks from previous scan`() {
        // DB has tracks from before -> overlay must NOT show even if scan is running or player hasn't prepared track yet
        assertFalse(
            shouldShowInitialScanOverlay(
                isScanning = true,
                hasTracksInDb = true,
                playerHasTrack = false
            )
        )
        assertFalse(
            shouldShowInitialScanOverlay(
                isScanning = false,
                hasTracksInDb = true,
                playerHasTrack = false
            )
        )
    }

    @Test
    fun `overlay closes immediately once the first track is loaded into the player`() {
        // Player has the first track loaded -> overlay MUST close
        assertFalse(
            shouldShowInitialScanOverlay(
                isScanning = false,
                hasTracksInDb = true,
                playerHasTrack = true
            )
        )

        // Even if a background scan is still completing, if player has a track loaded, overlay must not block
        assertFalse(
            shouldShowInitialScanOverlay(
                isScanning = true,
                hasTracksInDb = true,
                playerHasTrack = true
            )
        )
    }

    @Test
    fun `overlay dismisses if device has 0 songs after scan completes`() {
        // If device has no songs at all, scan completes and overlay must not hang indefinitely
        assertFalse(
            shouldShowInitialScanOverlay(
                isScanning = false,
                hasTracksInDb = false,
                playerHasTrack = false
            )
        )
    }

    @Test
    fun `isPlayerTrackLoaded checks both currentTrackUri and queue`() {
        assertFalse(isPlayerTrackLoaded(currentTrackUri = null, queueSize = 0))
        assertFalse(isPlayerTrackLoaded(currentTrackUri = "", queueSize = 0))

        assertTrue(isPlayerTrackLoaded(currentTrackUri = "content://audio/1", queueSize = 0))
        assertTrue(isPlayerTrackLoaded(currentTrackUri = null, queueSize = 5))
        assertTrue(isPlayerTrackLoaded(currentTrackUri = "content://audio/1", queueSize = 5))
    }
}
