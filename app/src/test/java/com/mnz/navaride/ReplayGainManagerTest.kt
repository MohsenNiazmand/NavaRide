package com.mnz.navaride

import com.mnz.navaride.playback.ReplayGainManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReplayGainManagerTest {

    @Test
    fun `null input returns null`() {
        assertNull(ReplayGainManager.parseTrackGainDb(null))
    }

    @Test
    fun `blank input returns null`() {
        assertNull(ReplayGainManager.parseTrackGainDb(""))
        assertNull(ReplayGainManager.parseTrackGainDb("   "))
    }

    @Test
    fun `parses negative dB value`() {
        assertEquals(-6.5f, ReplayGainManager.parseTrackGainDb("-6.5 dB"))
    }

    @Test
    fun `parses positive dB value`() {
        assertEquals(3.0f, ReplayGainManager.parseTrackGainDb("3.0 dB"))
    }

    @Test
    fun `parses dB without space`() {
        assertEquals(-2.0f, ReplayGainManager.parseTrackGainDb("-2.0dB"))
    }

    @Test
    fun `clampGain keeps value within range`() {
        assertEquals(15f, ReplayGainManager.clampGain(20f))
        assertEquals(-15f, ReplayGainManager.clampGain(-20f))
        assertEquals(5f, ReplayGainManager.clampGain(5f))
    }

    @Test
    fun `invalid tag returns null`() {
        assertNull(ReplayGainManager.parseTrackGainDb("not a number"))
    }
}
