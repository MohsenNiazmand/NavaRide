package com.mnz.navaride

import com.mnz.navaride.domain.playback.PlayOrderMode
import com.mnz.navaride.domain.playback.RepeatMode
import org.junit.Assert.assertEquals
import org.junit.Test

class PlayOrderModeTest {
    @Test fun cyclesThroughThreeStates() {
        assertEquals(PlayOrderMode.SHUFFLE, PlayOrderMode.NORMAL.next())
        assertEquals(PlayOrderMode.REPEAT_ONE, PlayOrderMode.SHUFFLE.next())
        assertEquals(PlayOrderMode.NORMAL, PlayOrderMode.REPEAT_ONE.next())
    }

    @Test fun derivesModeFromPlayerState() {
        RepeatMode.values().forEach { repeat ->
            assertEquals(PlayOrderMode.REPEAT_ONE.takeIf { repeat == RepeatMode.ONE } ?: PlayOrderMode.SHUFFLE,
                PlayOrderMode.from(true, repeat))
            assertEquals(PlayOrderMode.REPEAT_ONE.takeIf { repeat == RepeatMode.ONE } ?: PlayOrderMode.NORMAL,
                PlayOrderMode.from(false, repeat))
        }
    }

    @Test fun playerStateMatchesMode() {
        assertEquals(RepeatMode.ALL, PlayOrderMode.SHUFFLE.repeatMode)
        assertEquals(true, PlayOrderMode.SHUFFLE.shuffle)
        assertEquals(RepeatMode.ONE, PlayOrderMode.REPEAT_ONE.repeatMode)
        assertEquals(false, PlayOrderMode.REPEAT_ONE.shuffle)
    }
}
