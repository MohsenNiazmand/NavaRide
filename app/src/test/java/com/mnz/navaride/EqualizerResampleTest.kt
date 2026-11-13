package com.mnz.navaride

import com.mnz.navaride.audio.effects.EqualizerManager
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class EqualizerResampleTest {
    private val jazz = intArrayOf(200, 100, 0, 200, 300)

    @Test fun fiveBandDeviceKeepsPresetValues() =
        assertArrayEquals(jazz, EqualizerManager.resampleGains(jazz, EqualizerManager.PRESET_REFERENCE_HZ))

    @Test fun edgesAreClamped() {
        val out = EqualizerManager.resampleGains(jazz, listOf(30, 20000))
        assertEquals(200, out.first())
        assertEquals(300, out.last())
    }

    @Test fun threeBandDeviceInterpolates() {
        val out = EqualizerManager.resampleGains(jazz, listOf(60, 1000, 14000))
        assertEquals(3, out.size)
        assertEquals(200, out[0])
        assertEquals(300, out[2])
        assert(out[1] in 0..200)
    }
}
