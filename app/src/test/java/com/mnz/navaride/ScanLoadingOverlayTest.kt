package com.mnz.navaride

import com.mnz.navaride.ui.components.isPlayerTrackLoaded
import com.mnz.navaride.ui.components.shouldShowInitialScanOverlay
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScanLoadingOverlayTest {

    @Test
    fun `overlay shows when scanning is active and no tracks loaded in player`() {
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
    fun `overlay remains visible while tracks are being written to DB but player not yet loaded`() {
        // Room has tracks now, but player queue/first track has not loaded -> overlay must stay visible
        assertTrue(
            shouldShowInitialScanOverlay(
                isScanning = true,
                hasTracksInDb = true,
                playerHasTrack = false
            )
        )
    }

    @Test
    fun `overlay remains visible after scan completes while player prepares default queue`() {
        // Scan finished, tracks are in Room, but prepareDefaultQueue debounce/prepare is still running -> overlay stays visible
        assertTrue(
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
