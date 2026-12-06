package com.mnz.navaride.audio.visualizer

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** In-place radix-2 FFT. [re] and [im] must have the same power-of-two size. */
object Fft {
    fun transform(re: FloatArray, im: FloatArray, cosTable: FloatArray? = null, sinTable: FloatArray? = null) {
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
        val useTables = cosTable != null && sinTable != null && cosTable.size == n / 2
        var len = 2
        while (len <= n) {
            val half = len shr 1
            if (useTables) {
                val step = n / len
                var i = 0
                while (i < n) {
                    var tableIdx = 0
                    for (k in 0 until half) {
                        val wr = cosTable!![tableIdx]
                        val wi = sinTable!![tableIdx]
                        tableIdx += step
                        val ur = re[i + k]
                        val ui = im[i + k]
                        val vr = re[i + k + half] * wr - im[i + k + half] * wi
                        val vi = re[i + k + half] * wi + im[i + k + half] * wr
                        re[i + k] = ur + vr
                        im[i + k] = ui + vi
                        re[i + k + half] = ur - vr
                        im[i + k + half] = ui - vi
                    }
                    i += len
                }
            } else {
                val ang = -2.0 * PI / len
                val wlr = cos(ang).toFloat()
                val wli = sin(ang).toFloat()
                var i = 0
                while (i < n) {
                    var wr = 1f
                    var wi = 0f
                    for (k in 0 until half) {
                        val ur = re[i + k]
                        val ui = im[i + k]
                        val vr = re[i + k + half] * wr - im[i + k + half] * wi
                        val vi = re[i + k + half] * wi + im[i + k + half] * wr
                        re[i + k] = ur + vr
                        im[i + k] = ui + vi
                        re[i + k + half] = ur - vr
                        im[i + k + half] = ui - vi
                        val nwr = wr * wlr - wi * wli
                        wi = wr * wli + wi * wlr
                        wr = nwr
                    }
                    i += len
                }
            }
            len = len shl 1
        }
    }
}

/**
 * Turns a block of mono PCM samples (-1..1) into [bandCount] logarithmically spaced levels (0..1).
 * Runs on the audio thread, so buffers, twiddle tables, and band bin bounds are preallocated and reused.
 */
class SpectrumAnalyzer(
    val size: Int = 1024,
    val bandCount: Int = 32
) {
    private val window = FloatArray(size) { (0.5 - 0.5 * cos(2.0 * PI * it / (size - 1))).toFloat() }
    private val re = FloatArray(size)
    private val im = FloatArray(size)
    private val cosTable = FloatArray(size / 2) { cos(-2.0 * PI * it / size).toFloat() }
    private val sinTable = FloatArray(size / 2) { sin(-2.0 * PI * it / size).toFloat() }

    private var cachedSampleRate = -1
    private val firstBins = IntArray(bandCount)
    private val lastBins = IntArray(bandCount)
    private val normScale = size / 4f

    private fun ensureBinTable(sampleRate: Int) {
        if (cachedSampleRate == sampleRate) return
        cachedSampleRate = sampleRate
        val binHz = sampleRate.toDouble() / size
        val minHz = 40.0
        val maxHz = minOf(16000.0, sampleRate / 2.0 - binHz).coerceAtLeast(minHz + 1.0)
        val ratio = (maxHz / minHz).pow(1.0 / bandCount)
        val maxBin = size / 2 - 1
        for (b in 0 until bandCount) {
            val lo = minHz * ratio.pow(b)
            val hi = minHz * ratio.pow(b + 1)
            val first = (lo / binHz).toInt().coerceIn(1, maxBin)
            val last = (hi / binHz).toInt().coerceIn(first, maxBin)
            firstBins[b] = first
            lastBins[b] = last
        }
    }

    fun analyze(samples: FloatArray, sampleRate: Int, out: FloatArray) {
        ensureBinTable(sampleRate)
        for (i in 0 until size) {
            re[i] = samples[i] * window[i]
            im[i] = 0f
        }
        Fft.transform(re, im, cosTable, sinTable)

        for (b in 0 until bandCount) {
            val firstBin = firstBins[b]
            val lastBin = lastBins[b]
            var peakSq = 0f
            for (k in firstBin..lastBin) {
                val magSq = re[k] * re[k] + im[k] * im[k]
                if (magSq > peakSq) peakSq = magSq
            }
            val peak = sqrt(peakSq) / normScale
            val db = 20.0 * log10(peak.toDouble() + 1e-9)
            out[b] = ((db + 70.0) / 70.0).toFloat().coerceIn(0f, 1f)
        }
    }
}
