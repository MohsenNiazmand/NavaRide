package com.mnz.navaride

import com.mnz.navaride.audio.visualizer.SpectrumAnalyzer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class SpectrumAnalyzerTest {
    private val rate = 44100
    private val analyzer = SpectrumAnalyzer(size = 1024, bandCount = 32)

    private fun sine(hz: Double) = FloatArray(1024) { sin(2 * PI * hz * it / rate).toFloat() }

    private fun peakBand(samples: FloatArray): Int {
        val out = FloatArray(32)
        analyzer.analyze(samples, rate, out)
        return out.indices.maxByOrNull { out[it] }!!
    }

    @Test fun silenceProducesZeroLevels() {
        val out = FloatArray(32)
        analyzer.analyze(FloatArray(1024), rate, out)
        assertTrue(out.all { it == 0f })
    }

    @Test fun higherFrequencyLandsInHigherBand() {
        assertTrue(peakBand(sine(8000.0)) > peakBand(sine(1000.0)))
        assertTrue(peakBand(sine(1000.0)) > peakBand(sine(100.0)))
    }

    @Test fun loudToneIsNearFullLevel() {
        val out = FloatArray(32)
        analyzer.analyze(sine(1000.0), rate, out)
        assertTrue(out.max() > 0.9f)
    }

    @Test fun quieterToneHasLowerLevel() {
        val loud = FloatArray(32).also { analyzer.analyze(sine(1000.0), rate, it) }.max()
        val quiet = FloatArray(32).also { analyzer.analyze(FloatArray(1024) { i -> sine(1000.0)[i] * 0.05f }, rate, it) }.max()
        assertTrue(quiet < loud)
        assertEquals(true, quiet > 0f)
    }
}
