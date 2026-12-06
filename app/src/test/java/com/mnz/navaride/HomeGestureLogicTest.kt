package com.mnz.navaride

import com.mnz.navaride.feature.nowplaying.SingleFingerSwipeAction
import com.mnz.navaride.feature.nowplaying.TwoFingerAxis
import com.mnz.navaride.feature.nowplaying.applyVolumeDelta
import com.mnz.navaride.feature.nowplaying.classifySingleFingerSwipe
import com.mnz.navaride.feature.nowplaying.computeScrubTargetMs
import com.mnz.navaride.feature.nowplaying.computeVolumeSteps
import com.mnz.navaride.feature.nowplaying.isDoubleTap
import com.mnz.navaride.feature.nowplaying.resolveTwoFingerAxis
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeGestureLogicTest {

    @Test
    fun singleFingerSwipesClassifyAllFourDirections() {
        assertEquals(
            SingleFingerSwipeAction.NEXT_TRACK,
            classifySingleFingerSwipe(totalDx = -120f, totalDy = 15f, thresholdPx = 72f, sawMultiTouch = false)
        )
        assertEquals(
            SingleFingerSwipeAction.PREVIOUS_TRACK,
            classifySingleFingerSwipe(totalDx = 120f, totalDy = -20f, thresholdPx = 72f, sawMultiTouch = false)
        )
        assertEquals(
            SingleFingerSwipeAction.NEXT_FOLDER,
            classifySingleFingerSwipe(totalDx = 12f, totalDy = -110f, thresholdPx = 72f, sawMultiTouch = false)
        )
        assertEquals(
            SingleFingerSwipeAction.PREVIOUS_FOLDER,
            classifySingleFingerSwipe(totalDx = -10f, totalDy = 110f, thresholdPx = 72f, sawMultiTouch = false)
        )
    }

    @Test
    fun rejectsShortDiagonalMultiTouchOrDisabledSwipes() {
        assertEquals(
            SingleFingerSwipeAction.NONE,
            classifySingleFingerSwipe(totalDx = 40f, totalDy = 0f, thresholdPx = 72f, sawMultiTouch = false)
        )
        assertEquals(
            SingleFingerSwipeAction.NONE,
            classifySingleFingerSwipe(totalDx = 100f, totalDy = 95f, thresholdPx = 72f, sawMultiTouch = false)
        )
        assertEquals(
            SingleFingerSwipeAction.NONE,
            classifySingleFingerSwipe(totalDx = -150f, totalDy = 0f, thresholdPx = 72f, sawMultiTouch = true)
        )
        assertEquals(
            SingleFingerSwipeAction.NONE,
            classifySingleFingerSwipe(totalDx = 0f, totalDy = -120f, thresholdPx = 72f, sawMultiTouch = false, folderSwipeEnabled = false)
        )
    }

    @Test
    fun doubleTapRequiresTimelyAndCloseSecondTap() {
        assertTrue(
            isDoubleTap(
                lastTapTimeMs = 1000L,
                nowMs = 1220L,
                lastTapX = 200f,
                lastTapY = 200f,
                nowX = 215f,
                nowY = 190f
            )
        )
        assertFalse(
            isDoubleTap(
                lastTapTimeMs = 1000L,
                nowMs = 1500L, // too slow
                lastTapX = 200f,
                lastTapY = 200f,
                nowX = 205f,
                nowY = 205f
            )
        )
        assertFalse(
            isDoubleTap(
                lastTapTimeMs = 1000L,
                nowMs = 1150L,
                lastTapX = 100f,
                lastTapY = 100f,
                nowX = 300f, // too far apart
                nowY = 100f
            )
        )
    }

    @Test
    fun twoFingerVerticalDragComputesVolumeStepsAndClamps() {
        val up = computeVolumeSteps(accumulatedDy = -65f, stepPx = 26f)
        assertEquals(2, up.deltaSteps)
        assertEquals(-13f, up.remainingDy, 0.01f)

        val down = computeVolumeSteps(accumulatedDy = 80f, stepPx = 26f)
        assertEquals(-3, down.deltaSteps)
        assertEquals(2f, down.remainingDy, 0.01f)

        assertEquals(15, applyVolumeDelta(currentVolume = 14, deltaSteps = 5, maxVolume = 15))
        assertEquals(0, applyVolumeDelta(currentVolume = 1, deltaSteps = -5, maxVolume = 15))
    }

    @Test
    fun twoFingerHorizontalSeekAxisAndScrubCalculation() {
        assertEquals(
            TwoFingerAxis.HORIZONTAL_SEEK,
            resolveTwoFingerAxis(
                currentAxis = TwoFingerAxis.UNDECIDED,
                totalDx = 45f,
                totalDy = 10f,
                lockThresholdPx = 18f,
                volumeEnabled = true,
                seekEnabled = true
            )
        )
        assertEquals(
            TwoFingerAxis.VERTICAL_VOLUME,
            resolveTwoFingerAxis(
                currentAxis = TwoFingerAxis.UNDECIDED,
                totalDx = 8f,
                totalDy = -40f,
                lockThresholdPx = 18f,
                volumeEnabled = true,
                seekEnabled = true
            )
        )

        // 200s track, dragging +25% of width right -> +50s
        val forward = computeScrubTargetMs(
            startPositionMs = 60_000L,
            totalDx = 250f,
            gestureWidthPx = 1000f,
            durationMs = 200_000L
        )
        assertEquals(110_000L, forward)

        // Clamps to 0 and durationMs
        assertEquals(
            0L,
            computeScrubTargetMs(startPositionMs = 10_000L, totalDx = -500f, gestureWidthPx = 1000f, durationMs = 200_000L)
        )
        assertEquals(
            200_000L,
            computeScrubTargetMs(startPositionMs = 180_000L, totalDx = 500f, gestureWidthPx = 1000f, durationMs = 200_000L)
        )
    }
}
