package com.mnz.navaride.feature.nowplaying

import kotlin.math.abs
import kotlin.math.hypot

enum class HorizontalSwipeAction {
    NONE,
    NEXT,
    PREVIOUS
}

enum class SingleFingerSwipeAction {
    NONE,
    NEXT_TRACK,
    PREVIOUS_TRACK,
    NEXT_FOLDER,
    PREVIOUS_FOLDER
}

/**
 * Pure classification of a 1-finger swipe on the Home gesture zone:
 * - Horizontal (`|dx| >= |dy| * 1.35`): Left (`dx < 0`) = [SingleFingerSwipeAction.NEXT_TRACK],
 *   Right (`dx > 0`) = [SingleFingerSwipeAction.PREVIOUS_TRACK].
 * - Vertical (`|dy| >= |dx| * 1.35`): Up (`dy < 0`) = [SingleFingerSwipeAction.NEXT_FOLDER],
 *   Down (`dy > 0`) = [SingleFingerSwipeAction.PREVIOUS_FOLDER].
 * - Rejects gestures below [thresholdPx], ambiguous diagonals, or any gesture where multi-touch occurred.
 */
fun classifySingleFingerSwipe(
    totalDx: Float,
    totalDy: Float,
    thresholdPx: Float,
    sawMultiTouch: Boolean,
    trackSwipeEnabled: Boolean = true,
    folderSwipeEnabled: Boolean = true
): SingleFingerSwipeAction {
    if (sawMultiTouch || thresholdPx <= 0f) return SingleFingerSwipeAction.NONE
    val absX = abs(totalDx)
    val absY = abs(totalDy)

    if (trackSwipeEnabled && absX >= thresholdPx && absX >= absY * 1.35f) {
        return if (totalDx < 0f) SingleFingerSwipeAction.NEXT_TRACK else SingleFingerSwipeAction.PREVIOUS_TRACK
    }
    if (folderSwipeEnabled && absY >= thresholdPx && absY >= absX * 1.35f) {
        return if (totalDy < 0f) SingleFingerSwipeAction.NEXT_FOLDER else SingleFingerSwipeAction.PREVIOUS_FOLDER
    }
    return SingleFingerSwipeAction.NONE
}

/**
 * Pure check for whether two taps constitute a valid double-tap.
 */
fun isDoubleTap(
    lastTapTimeMs: Long,
    nowMs: Long,
    lastTapX: Float,
    lastTapY: Float,
    nowX: Float,
    nowY: Float,
    maxDelayMs: Long = 350L,
    maxDistancePx: Float = 80f
): Boolean {
    if (lastTapTimeMs <= 0L) return false
    val dt = nowMs - lastTapTimeMs
    if (dt < 0L || dt > maxDelayMs) return false
    return hypot(nowX - lastTapX, nowY - lastTapY) <= maxDistancePx
}

data class VolumeStepResult(
    val deltaSteps: Int,
    val remainingDy: Float
)

/**
 * Converts accumulated 2-finger vertical drag (`dy < 0` means dragging up = volume increase,
 * `dy > 0` means dragging down = volume decrease) into discrete volume steps and leftover delta.
 */
fun computeVolumeSteps(
    accumulatedDy: Float,
    stepPx: Float
): VolumeStepResult {
    if (stepPx <= 0f) return VolumeStepResult(0, accumulatedDy)
    var rem = accumulatedDy
    var steps = 0
    while (rem <= -stepPx) {
        steps++
        rem += stepPx
    }
    while (rem >= stepPx) {
        steps--
        rem -= stepPx
    }
    return VolumeStepResult(deltaSteps = steps, remainingDy = rem)
}

fun applyVolumeDelta(currentVolume: Int, deltaSteps: Int, maxVolume: Int): Int {
    if (maxVolume <= 0) return 0
    return (currentVolume + deltaSteps).coerceIn(0, maxVolume)
}
