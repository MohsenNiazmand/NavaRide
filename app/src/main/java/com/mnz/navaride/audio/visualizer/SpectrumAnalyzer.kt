package com.mnz.navaride.audio.visualizer

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** In-place radix-2 FFT. [re] and [im] must have the same power-of-two size. */
object Fft {
    fun transform(re: FloatArray, im: FloatArray) {
        val n = re.size
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j xor bit
            if (i < j) {
                val tr = re[i]; re[i] = re[j]; re[j] = tr
                val ti = im[i]; im[i] = im[j]; im[j] = ti
            }
        }
        var len = 2
        while (len <= n) {
            val ang = -2.0 * PI / len
            val wlr = cos(ang).toFloat()
            val wli = sin(ang).toFloat()
            var i = 0
            while (i < n) {
                var wr = 1f
                var wi = 0f
                for (k in 0 until len / 2) {
                    val ur = re[i + k]
                    val ui = im[i + k]
                    val vr = re[i + k + len / 2] * wr - im[i + k + len / 2] * wi
                    val vi = re[i + k + len / 2] * wi + im[i + k + len / 2] * wr
                    re[i + k] = ur + vr
                    im[i + k] = ui + vi
                    re[i + k + len / 2] = ur - vr
                    im[i + k + len / 2] = ui - vi
                    val nwr = wr * wlr - wi * wli
                    wi = wr * wli + wi * wlr
                    wr = nwr
                }
                i += len
            }
            len = len shl 1
        }
    }
}

/**
 * Turns a block of mono PCM samples (-1..1) into [bandCount] logarithmically spaced levels (0..1).
 * Runs on the audio thread, so buffers are preallocated and reused.
 */
class SpectrumAnalyzer(
    val size: Int = 1024,
    val bandCount: Int = 32
) {
    private val window = FloatArray(size) { (0.5 - 0.5 * cos(2.0 * PI * it / (size - 1))).toFloat() }
    private val re = FloatArray(size)
    private val im = FloatArray(size)

    fun analyze(samples: FloatArray, sampleRate: Int, out: FloatArray) {
        for (i in 0 until size) {
            re[i] = samples[i] * window[i]
            im[i] = 0f
        }
        Fft.transform(re, im)

        val binHz = sampleRate.toDouble() / size
        val minHz = 40.0
        val maxHz = minOf(16000.0, sampleRate / 2.0 - binHz)
        val ratio = (maxHz / minHz).pow(1.0 / bandCount)
        for (b in 0 until bandCount) {
            val lo = minHz * ratio.pow(b)
            val hi = minHz * ratio.pow(b + 1)
            val firstBin = (lo / binHz).toInt().coerceIn(1, size / 2 - 1)
            val lastBin = (hi / binHz).toInt().coerceIn(firstBin, size / 2 - 1)
            var peak = 0f
            for (k in firstBin..lastBin) {
                val mag = sqrt(re[k] * re[k] + im[k] * im[k]) / (size / 4f)
                if (mag > peak) peak = mag
            }
            val db = 20.0 * log10(peak.toDouble() + 1e-9)
            out[b] = ((db + 70.0) / 70.0).toFloat().coerceIn(0f, 1f)
        }
    }
}
