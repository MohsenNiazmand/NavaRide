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
    @Volatile private var dirty = true
    private var bank: EqFilterBank? = null
    private var channels = 2

    /** Safe to call from any thread; applied on the audio thread before the next buffer. */
    fun setGains(gainsDb: FloatArray) {
        pendingGainsDb = gainsDb.copyOf()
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
        }
        val output = replaceOutputBuffer(size)
        if (filters.isFlat) {
            output.put(inputBuffer)
        } else {
            val input = inputBuffer.order(ByteOrder.nativeOrder())
            output.order(ByteOrder.nativeOrder())
            var channel = 0
            while (input.remaining() >= 2) {
                val x = input.short / 32768f
                val y = filters.process(x, channel)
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
