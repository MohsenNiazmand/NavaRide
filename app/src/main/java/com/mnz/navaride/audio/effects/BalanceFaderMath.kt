package com.mnz.navaride.audio.effects

import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Sound stage position inside the car cabin.
 * - [balance]: `-1f` (full Left) .. `0f` (Center) .. `+1f` (full Right)
 * - [fader]: `-1f` (full Rear) .. `0f` (Center) .. `+1f` (full Front)
 */
data class BalanceFaderState(
    val balance: Float = 0f,
    val fader: Float = 0f
) {
    val isCentered: Boolean
        get() = abs(balance) < 0.005f && abs(fader) < 0.005f

    /** Discrete integer step (-10..+10) for head-unit display. */
    val balanceStep: Int
        get() = (balance * 10f).roundToInt().coerceIn(-10, 10)

    /** Discrete integer step (-10..+10) for head-unit display. */
    val faderStep: Int
        get() = (fader * 10f).roundToInt().coerceIn(-10, 10)
}

/** Normalized per-corner speaker intensity (0f..1f) for UI visualization. */
data class SpeakerWeights(
    val frontLeft: Float,
    val frontRight: Float,
    val rearLeft: Float,
    val rearRight: Float
)

/**
 * Computes normalized intensity for the 4 cabin corners (FL, FR, RL, RR) from [balance] and [fader].
 */
fun computeSpeakerWeights(balance: Float, fader: Float): SpeakerWeights {
    val b = balance.coerceIn(-1f, 1f)
    val f = fader.coerceIn(-1f, 1f)
    val left = if (b > 0f) (1f - b).coerceIn(0f, 1f) else 1f
    val right = if (b < 0f) (1f + b).coerceIn(0f, 1f) else 1f
    val front = if (f < 0f) (1f + f).coerceIn(0f, 1f) else 1f
    val rear = if (f > 0f) (1f - f).coerceIn(0f, 1f) else 1f
    return SpeakerWeights(
        frontLeft = left * front,
        frontRight = right * front,
        rearLeft = left * rear,
        rearRight = right * rear
    )
}

/**
 * Computes per-channel linear gain multipliers for PCM processing.
 * - 2-channel stereo (`L, R`): applies Left/Right balance.
 * - 4-channel quad (`FL, FR, RL, RR`): applies both Left/Right balance and Front/Rear fader.
 * - 6+ channel surround (`FL, FR, FC, LFE, RL, RR, ...`): applies balance + fader to front/rear pairs.
 */
fun computeChannelGains(balance: Float, fader: Float, channelCount: Int): FloatArray {
    if (channelCount <= 0) return FloatArray(0)
    if (channelCount == 1) return floatArrayOf(1f)

    val b = balance.coerceIn(-1f, 1f)
    val f = fader.coerceIn(-1f, 1f)
    val left = if (b > 0f) (1f - b).coerceIn(0f, 1f) else 1f
    val right = if (b < 0f) (1f + b).coerceIn(0f, 1f) else 1f
    val front = if (f < 0f) (1f + f).coerceIn(0f, 1f) else 1f
    val rear = if (f > 0f) (1f - f).coerceIn(0f, 1f) else 1f

    return when {
        channelCount == 2 -> floatArrayOf(left, right)
        channelCount == 4 -> floatArrayOf(
            left * front,
            right * front,
            left * rear,
            right * rear
        )
        channelCount >= 6 -> FloatArray(channelCount) { ch ->
            when (ch) {
                0 -> left * front
                1 -> right * front
                2 -> ((left + right) * 0.5f) * front
                3 -> 1f
                4 -> left * rear
                5 -> right * rear
                else -> 1f
            }
        }
        else -> FloatArray(channelCount) { ch ->
            when (ch) {
                0 -> left
                1 -> right
                else -> 1f
            }
        }
    }
}
