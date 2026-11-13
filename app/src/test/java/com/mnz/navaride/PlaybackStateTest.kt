package com.mnz.navaride

import com.mnz.navaride.domain.playback.PlaybackState
import com.mnz.navaride.domain.playback.RepeatMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class PlaybackStateTest {

    @Test
    fun `default playback state is idle and empty`() {
        val state = PlaybackState()
        assertNull(state.currentTrackId)
        assertNull(state.currentTrackUri)
        assertFalse(state.isPlaying)
        assertFalse(state.isLoading)
        assertEquals(0L, state.currentPositionMs)
        assertEquals(0L, state.durationMs)
        assertEquals(RepeatMode.OFF, state.repeatMode)
        assertFalse(state.shuffleMode)
    }

    @Test
    fun `playback state copy updates properties correctly`() {
        val state = PlaybackState().copy(
            title = "Test Song",
            artist = "Test Artist",
            isPlaying = true,
            currentPositionMs = 1500L,
            durationMs = 300000L,
            repeatMode = RepeatMode.ALL
        )

        assertEquals("Test Song", state.title)
        assertEquals("Test Artist", state.artist)
        assertEquals(true, state.isPlaying)
        assertEquals(1500L, state.currentPositionMs)
        assertEquals(300000L, state.durationMs)
        assertEquals(RepeatMode.ALL, state.repeatMode)
    }
}
