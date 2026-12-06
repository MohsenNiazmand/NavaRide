package com.mnz.navaride

import com.mnz.navaride.core.perf.PerformanceProfile
import com.mnz.navaride.core.perf.VisualizerQuality
import com.mnz.navaride.core.perf.decideIsLite
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PerformanceProfileTest {

    @Test
    fun strongDevice_defaultsToFull() {
        val lite = decideIsLite(
            isLowRam = false,
            memClassMb = 256,
            totalMemBytes = 6L * 1024 * 1024 * 1024,
            cores = 8,
            sdkInt = 33,
            is32BitOnly = false
        )
        assertFalse(lite)
    }

    @Test
    fun burmester2GbHeadUnit_defaultsToLite() {
        val lite = decideIsLite(
            isLowRam = false,
            memClassMb = 192,
            totalMemBytes = 2L * 1024 * 1024 * 1024,
            cores = 4,
            sdkInt = 29,
            is32BitOnly = true
        )
        assertTrue(lite)
    }

    @Test
    fun lowRamFlag_forcesLite() {
        assertTrue(
            decideIsLite(
                isLowRam = true,
                memClassMb = 512,
                totalMemBytes = 8L * 1024 * 1024 * 1024,
                cores = 8,
                sdkInt = 34,
                is32BitOnly = false
            )
        )
    }

    @Test
    fun lowHeapClass_forcesLite() {
        assertTrue(
            decideIsLite(
                isLowRam = false,
                memClassMb = 128,
                totalMemBytes = 4L * 1024 * 1024 * 1024,
                cores = 8,
                sdkInt = 31,
                is32BitOnly = false
            )
        )
    }

    @Test
    fun quadCoreAndroid10OrOlder_forcesLite() {
        assertTrue(
            decideIsLite(
                isLowRam = false,
                memClassMb = 256,
                totalMemBytes = 4L * 1024 * 1024 * 1024,
                cores = 4,
                sdkInt = 29,
                is32BitOnly = false
            )
        )
    }

    @Test
    fun bit32Only_forcesLite() {
        assertTrue(
            decideIsLite(
                isLowRam = false,
                memClassMb = 256,
                totalMemBytes = 4L * 1024 * 1024 * 1024,
                cores = 8,
                sdkInt = 31,
                is32BitOnly = true
            )
        )
    }

    @Test
    fun visualizerOverride_appliesCorrectly() {
        val off = PerformanceProfile.Full.withVisualizerQuality(VisualizerQuality.OFF)
        assertFalse(off.enableVisualizer)

        val low = PerformanceProfile.Full.withVisualizerQuality(VisualizerQuality.LOW)
        assertTrue(low.enableVisualizer)
        assertEquals(15, low.visualizerFps)
        assertEquals(16, low.visualizerBands)

        val high = PerformanceProfile.Lite.withVisualizerQuality(VisualizerQuality.HIGH)
        assertTrue(high.enableVisualizer)
        assertEquals(30, high.visualizerFps)
        assertEquals(32, high.visualizerBands)
    }
}
