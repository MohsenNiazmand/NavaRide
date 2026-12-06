package com.mnz.navaride.audio.visualizer

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Pass-through audio processor that analyses the decoded PCM stream, so the visualizer follows
 * the music itself: no microphone is used and the system volume has no effect on it.
 *
 * When [VisualizerBus.enabled] is false (Home tab not visible, app backgrounded, or visualizer off),
 * analysis is completely bypassed so the audio thread does zero FFT work.
 */
@UnstableApi
class SpectrumAudioProcessor(
    fftSize: Int = 1024,
    private val publish: (FloatArray) -> Unit = VisualizerBus::publish
) : BaseAudioProcessor() {

    private val analyzer = SpectrumAnalyzer(size = fftSize, bandCount = VisualizerBus.BANDS)
    private val ring = FloatArray(analyzer.size)
    private val ordered = FloatArray(analyzer.size)
    private val scratchOut = FloatArray(VisualizerBus.BANDS)
    private var writePos = 0
    private var sinceLast = 0
    private var channels = 2
    private var sampleRate = 44100

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) return AudioFormat.NOT_SET
        channels = inputAudioFormat.channelCount.coerceAtLeast(1)
        sampleRate = inputAudioFormat.sampleRate
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val size = inputBuffer.remaining()
        if (size == 0) return
        if (VisualizerBus.enabled) {
            analyse(inputBuffer.duplicate().order(ByteOrder.nativeOrder()))
        }
        replaceOutputBuffer(size).put(inputBuffer).flip()
    }

    private fun analyse(buffer: ByteBuffer) {
        val frameBytes = 2 * channels
        val invChannels = 1f / (32768f * channels)
        val hop = (sampleRate / VisualizerBus.targetFps.coerceIn(10, 60)).coerceAtLeast(1)
        val ringLen = ring.size
        while (buffer.remaining() >= frameBytes) {
            var sum = 0f
            for (c in 0 until channels) sum += buffer.short
            ring[writePos] = sum * invChannels
            if (++writePos == ringLen) writePos = 0
            if (++sinceLast >= hop) {
                sinceLast = 0
                val tail = ringLen - writePos
                System.arraycopy(ring, writePos, ordered, 0, tail)
                if (writePos > 0) {
                    System.arraycopy(ring, 0, ordered, tail, writePos)
                }
                analyzer.analyze(ordered, sampleRate, scratchOut)
                publish(scratchOut.copyOf())
            }
        }
    }

    override fun onFlush() {
        ring.fill(0f)
        writePos = 0
        sinceLast = 0
    }

    override fun onReset() {
        onFlush()
        publish(FloatArray(VisualizerBus.BANDS))
    }
}
