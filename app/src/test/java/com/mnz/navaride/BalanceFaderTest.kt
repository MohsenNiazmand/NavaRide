package com.mnz.navaride

import com.mnz.navaride.audio.effects.EqualizerManager
import com.mnz.navaride.audio.effects.computeChannelGains
import com.mnz.navaride.audio.effects.computeSpeakerWeights
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BalanceFaderTest {

    @Test
    fun stereoChannelGainsAtCenterLeftAndRight() {
        val center = computeChannelGains(0f, 0f, 2)
        assertEquals(1f, center[0], 0.001f)
        assertEquals(1f, center[1], 0.001f)

        val fullLeft = computeChannelGains(-1f, 0f, 2)
        assertEquals(1f, fullLeft[0], 0.001f)
        assertEquals(0f, fullLeft[1], 0.001f)

        val fullRight = computeChannelGains(1f, 0f, 2)
        assertEquals(0f, fullRight[0], 0.001f)
        assertEquals(1f, fullRight[1], 0.001f)

        val halfRight = computeChannelGains(0.5f, 0f, 2)
        assertEquals(0.5f, halfRight[0], 0.001f)
        assertEquals(1f, halfRight[1], 0.001f)
    }

    @Test
    fun quadChannelGainsApplyBothBalanceAndFader() {
        // Full front-left: FL=1, FR=0, RL=0, RR=0
        val frontLeft = computeChannelGains(-1f, 1f, 4)
        assertEquals(1f, frontLeft[0], 0.001f)
        assertEquals(0f, frontLeft[1], 0.001f)
        assertEquals(0f, frontLeft[2], 0.001f)
        assertEquals(0f, frontLeft[3], 0.001f)

        // Rear-center: FL=0, FR=0, RL=1, RR=1
        val rearCenter = computeChannelGains(0f, -1f, 4)
        assertEquals(0f, rearCenter[0], 0.001f)
        assertEquals(0f, rearCenter[1], 0.001f)
        assertEquals(1f, rearCenter[2], 0.001f)
        assertEquals(1f, rearCenter[3], 0.001f)
    }

    @Test
    fun speakerWeightsMatchCornerPositions() {
        val weights = computeSpeakerWeights(balance = -0.5f, fader = 0.5f)
        assertEquals(1.0f, weights.frontLeft, 0.001f)
        assertEquals(0.5f, weights.frontRight, 0.001f)
        assertEquals(0.5f, weights.rearLeft, 0.001f)
        assertEquals(0.25f, weights.rearRight, 0.001f)
    }

    @Test
    fun equalizerManagerNudgeAndResetBalanceFader() {
        val manager = EqualizerManager(context = null)
        assertTrue(manager.balanceFader.value.isCentered)

        manager.nudgeBalanceFader(deltaBalance = -0.1f, deltaFader = 0.1f)
        assertFalse(manager.balanceFader.value.isCentered)
        assertEquals(-1, manager.balanceFader.value.balanceStep)
        assertEquals(1, manager.balanceFader.value.faderStep)

        manager.setBalanceFader(1.5f, -2.0f) // clamped
        assertEquals(10, manager.balanceFader.value.balanceStep)
        assertEquals(-10, manager.balanceFader.value.faderStep)

        manager.resetBalanceFader()
        assertTrue(manager.balanceFader.value.isCentered)
        assertEquals(0, manager.balanceFader.value.balanceStep)
        assertEquals(0, manager.balanceFader.value.faderStep)
    }
}
