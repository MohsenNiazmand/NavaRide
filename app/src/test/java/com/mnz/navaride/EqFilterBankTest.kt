package com.mnz.navaride

import com.mnz.navaride.audio.effects.EqBands
import com.mnz.navaride.audio.effects.EqFilterBank
import com.mnz.navaride.audio.effects.EqPreset
import com.mnz.navaride.audio.effects.EqualizerManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

class EqFilterBankTest {
    private val rate = 44100

    /** Peak amplitude of a steady sine after the filters have settled. */
    private fun gainAt(hz: Double, gains: FloatArray): Double {
        val bank = EqFilterBank(rate, 1)
        bank.setGains(gains)
        var peak = 0.0
        for (i in 0 until rate) {
            val y = bank.process(sin(2 * PI * hz * i / rate).toFloat() * 0.25f, 0)
            if (i > rate / 2) peak = maxOf(peak, abs(y.toDouble()))
        }
        return peak / 0.25
    }

    private fun gains(band: Int, db: Float) = FloatArray(EqBands.COUNT).also { it[band] = db }

    @Test fun flatGainsAreBypassed() {
        val bank = EqFilterBank(rate, 2)
        bank.setGains(FloatArray(EqBands.COUNT))
        assertTrue(bank.isFlat)
        assertEquals(0.5f, bank.process(0.5f, 0), 1e-6f)
    }

    @Test fun boostedBandRaisesItsFrequencyRelativeToFarAwayOnes() {
        val g = gains(5, 6f) // 1 kHz, +6 dB
        val atCenter = gainAt(1000.0, g)
        val far = gainAt(100.0, g)
        assertTrue("center $atCenter should exceed far $far by about 6 dB", atCenter / far > 1.8)
    }

    @Test fun preampKeepsBoostedSignalFromExceedingInput() {
        val g = gains(5, 6f)
        // With the preamp the boosted center frequency stays near unity, never ~2x.
        assertEquals(1.0, gainAt(1000.0, g), 0.1)
    }

    @Test fun cutBandLowersItsFrequency() {
        assertTrue(gainAt(1000.0, gains(5, -6f)) < 0.6)
    }

    @Test fun everyPresetHasOneValuePerBandWithinRange() {
        EqPreset.values().filter { it != EqPreset.CUSTOM_1 && it != EqPreset.CUSTOM_2 }.forEach { preset ->
            val values = EqualizerManager.PRESET_GAINS.getValue(preset)
            assertEquals(EqBands.COUNT, values.size)
            assertTrue(values.all { it in EqBands.MIN_MILLIBEL..EqBands.MAX_MILLIBEL })
        }
    }
}
