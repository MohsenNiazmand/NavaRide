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
 */
@UnstableApi
class SpectrumAudioProcessor(
    private val publish: (FloatArray) -> Unit = VisualizerBus::publish
) : BaseAudioProcessor() {

    private val analyzer = SpectrumAnalyzer(bandCount = VisualizerBus.BANDS)
    private val ring = FloatArray(analyzer.size)
    private val ordered = FloatArray(analyzer.size)
    private var writePos = 0
    private var sinceLast = 0
    private var hop = 1
    private var channels = 2
    private var sampleRate = 44100

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) return AudioFormat.NOT_SET
        channels = inputAudioFormat.channelCount.coerceAtLeast(1)
        sampleRate = inputAudioFormat.sampleRate
        hop = (sampleRate / 30).coerceAtLeast(1)
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val size = inputBuffer.remaining()
        if (size == 0) return
        analyse(inputBuffer.duplicate().order(ByteOrder.nativeOrder()))
        replaceOutputBuffer(size).put(inputBuffer).flip()
    }

    private fun analyse(buffer: ByteBuffer) {
        val frameBytes = 2 * channels
        while (buffer.remaining() >= frameBytes) {
            var sum = 0f
            for (c in 0 until channels) sum += buffer.short / 32768f
            ring[writePos] = sum / channels
            writePos = (writePos + 1) % ring.size
            if (++sinceLast >= hop) {
                sinceLast = 0
                for (i in ring.indices) ordered[i] = ring[(writePos + i) % ring.size]
                val out = FloatArray(VisualizerBus.BANDS)
                analyzer.analyze(ordered, sampleRate, out)
                publish(out)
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
