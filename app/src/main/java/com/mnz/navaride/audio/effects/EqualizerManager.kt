package com.mnz.navaride.audio.effects

import android.media.audiofx.Equalizer

/**
 * Manages equalizer state and applies it to the audio session.
 * Device-capability-aware; silently marks unavailable on unsupported hardware.
 */
class EqualizerManager {

    private var equalizer: Equalizer? = null
    private var audioSessionId: Int = 0
    var capability: EqualizerCapability = EqualizerCapability.Unsupported
        private set

    var currentPreset: EqPreset = EqPreset.FLAT
        private set

    // 5-band gain arrays in millibel for each preset (60Hz, 230Hz, 910Hz, 3.6kHz, 14kHz)
    private val presetGains: Map<EqPreset, IntArray> = mapOf(
        EqPreset.FLAT        to intArrayOf(0, 0, 0, 0, 0),
        EqPreset.POP         to intArrayOf(-100, 200, 400, 200, -100),
        EqPreset.ROCK        to intArrayOf(400, 200, -100, 200, 400),
        EqPreset.JAZZ        to intArrayOf(200, 100, 0, 200, 300),
        EqPreset.CLASSICAL   to intArrayOf(500, 300, -200, 300, 400),
        EqPreset.HIPHOP      to intArrayOf(500, 300, 0, -100, 200),
        EqPreset.ELECTRONIC  to intArrayOf(400, 100, -100, 200, 400),
        EqPreset.VOCAL       to intArrayOf(-200, 0, 400, 300, 100),
        EqPreset.ACOUSTIC    to intArrayOf(400, 300, 100, 300, 200),
        EqPreset.CUSTOM_1    to intArrayOf(0, 0, 0, 0, 0),
        EqPreset.CUSTOM_2    to intArrayOf(0, 0, 0, 0, 0)
    )

    fun init(sessionId: Int) {
        audioSessionId = sessionId
        try {
            val eq = Equalizer(0, sessionId)
            val range = eq.getBandLevelRange()
            val bands = (0 until eq.numberOfBands).map { i ->
                BandInfo(
                    centerHz = eq.getCenterFreq(i.toShort()) / 1000,
                    minMilliBel = range[0].toInt(),
                    maxMilliBel = range[1].toInt()
                )
            }
            eq.enabled = true
            equalizer = eq
            capability = EqualizerCapability.Available(bands)
        } catch (e: Exception) {
            capability = EqualizerCapability.Unsupported
        }
    }

    fun applyPreset(preset: EqPreset) {
        currentPreset = preset
        val eq = equalizer ?: return
        val gains = presetGains[preset] ?: return
        try {
            gains.forEachIndexed { i, gain ->
                if (i < eq.numberOfBands) {
                    eq.setBandLevel(i.toShort(), gain.toShort())
                }
            }
        } catch (e: Exception) {
            capability = EqualizerCapability.Unsupported
        }
    }

    fun setBandGain(band: Int, gainMilliBel: Int) {
        try {
            equalizer?.setBandLevel(band.toShort(), gainMilliBel.toShort())
        } catch (e: Exception) {
            capability = EqualizerCapability.Unsupported
        }
    }

    fun releaseEffect() {
        equalizer?.release()
        equalizer = null
    }
}
