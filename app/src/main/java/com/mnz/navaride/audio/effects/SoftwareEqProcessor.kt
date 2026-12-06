package com.mnz.navaride.audio.effects

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * 10-band equalizer applied inside the player's audio pipeline. It does not depend on the
 * device's audio effect support, so it behaves the same on every head unit. Only 16-bit PCM
 * is processed; other formats pass through unchanged.
 */
@UnstableApi
class SoftwareEqProcessor : BaseAudioProcessor() {

    @Volatile private var pendingGainsDb = FloatArray(EqBands.COUNT)
    @Volatile private var pendingBalance = 0f
    @Volatile private var pendingFader = 0f
    @Volatile private var dirty = true
    private var bank: EqFilterBank? = null
    private var channels = 2
    private var channelGains = floatArrayOf(1f, 1f)
    private var isBalanceFaderNeutral = true

    /** Safe to call from any thread; applied on the audio thread before the next buffer. */
    fun setGains(gainsDb: FloatArray) {
        pendingGainsDb = gainsDb.copyOf()
        dirty = true
    }

    /** Safe to call from any thread; applied on the audio thread before the next buffer. */
    fun setBalanceFader(balance: Float, fader: Float) {
        pendingBalance = balance.coerceIn(-1f, 1f)
        pendingFader = fader.coerceIn(-1f, 1f)
        dirty = true
    }

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) return AudioFormat.NOT_SET
        channels = inputAudioFormat.channelCount.coerceAtLeast(1)
        bank = EqFilterBank(inputAudioFormat.sampleRate, channels)
        dirty = true
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val size = inputBuffer.remaining()
        if (size == 0) return
        val filters = bank
        if (filters == null) {
            replaceOutputBuffer(size).put(inputBuffer).flip()
            return
        }
        if (dirty) {
            dirty = false
            filters.setGains(pendingGainsDb)
            val b = pendingBalance
            val f = pendingFader
            channelGains = computeChannelGains(b, f, channels)
            isBalanceFaderNeutral = channelGains.all { kotlin.math.abs(it - 1f) < 0.005f }
        }
        val output = replaceOutputBuffer(size)
        if (filters.isFlat && isBalanceFaderNeutral) {
            output.put(inputBuffer)
        } else {
            val input = inputBuffer.order(ByteOrder.nativeOrder())
            output.order(ByteOrder.nativeOrder())
            val applyEq = !filters.isFlat
            val gains = channelGains
            var channel = 0
            while (input.remaining() >= 2) {
                var y = input.short / 32768f
                if (applyEq) {
                    y = filters.process(y, channel)
                }
                y *= gains[channel]
                output.putShort((y * 32768f).toInt().coerceIn(-32768, 32767).toShort())
                channel = (channel + 1) % channels
            }
        }
        output.flip()
    }

    override fun onFlush() {
        bank?.reset()
    }

    override fun onReset() {
        bank = null
    }
}
