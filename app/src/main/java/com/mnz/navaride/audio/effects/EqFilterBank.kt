package com.mnz.navaride.audio.effects

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin

/** Center frequencies of the 10-band software equalizer (one octave apart). */
object EqBands {
    val CENTERS = intArrayOf(31, 62, 125, 250, 500, 1000, 2000, 4000, 8000, 16000)
    const val COUNT = 10
    const val MIN_MILLIBEL = -1200
    const val MAX_MILLIBEL = 1200
    const val Q = 1.414
}

/**
 * Ten cascaded peaking biquad filters (RBJ cookbook) with per-channel state.
 * Pure Kotlin so the audio math can be unit tested. When any band boosts, a matching preamp
 * cut keeps the result below full scale to avoid clipping.
 */
class EqFilterBank(private val sampleRate: Int, private val channels: Int) {
    private val n = EqBands.COUNT
    private val b0 = DoubleArray(n)
    private val b1 = DoubleArray(n)
    private val b2 = DoubleArray(n)
    private val a1 = DoubleArray(n)
    private val a2 = DoubleArray(n)
    private val enabled = BooleanArray(n)
    private val z1 = Array(channels) { DoubleArray(n) }
    private val z2 = Array(channels) { DoubleArray(n) }
    private var preamp = 1.0

    /** True when no band changes the sound, so samples can pass through untouched. */
    var isFlat: Boolean = true
        private set

    fun setGains(gainsDb: FloatArray) {
        var maxBoost = 0f
        var any = false
        for (i in 0 until n) {
            val gain = gainsDb.getOrElse(i) { 0f }
            val fc = EqBands.CENTERS[i]
            if (abs(gain) < 0.05f || fc >= sampleRate * 0.45) {
                enabled[i] = false
                continue
            }
            val a = 10.0.pow(gain / 40.0)
            val w0 = 2.0 * PI * fc / sampleRate
            val alpha = sin(w0) / (2.0 * EqBands.Q)
            val cosW = cos(w0)
            val a0 = 1.0 + alpha / a
            b0[i] = (1.0 + alpha * a) / a0
            b1[i] = -2.0 * cosW / a0
            b2[i] = (1.0 - alpha * a) / a0
            a1[i] = -2.0 * cosW / a0
            a2[i] = (1.0 - alpha / a) / a0
            enabled[i] = true
            any = true
            maxBoost = max(maxBoost, gain)
        }
        preamp = 10.0.pow(-maxBoost / 20.0)
        isFlat = !any
    }

    fun reset() {
        for (c in 0 until channels) {
            z1[c].fill(0.0)
            z2[c].fill(0.0)
        }
    }

    /** Filters one sample (-1..1) of [channel]. */
    fun process(sample: Float, channel: Int): Float {
        var v = sample.toDouble()
        val s1 = z1[channel]
        val s2 = z2[channel]
        for (i in 0 until n) {
            if (!enabled[i]) continue
            val y = b0[i] * v + s1[i]
            s1[i] = b1[i] * v - a1[i] * y + s2[i]
            s2[i] = b2[i] * v - a2[i] * y
            v = y
        }
        return (v * preamp).toFloat()
    }
}
