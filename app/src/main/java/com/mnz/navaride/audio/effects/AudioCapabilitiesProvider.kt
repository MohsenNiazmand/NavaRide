package com.mnz.navaride.audio.effects

import android.media.audiofx.Equalizer

class AudioCapabilitiesProvider {
    fun getEqualizerCapability(audioSessionId: Int = 0): EqualizerCapability {
        return try {
            val eq = Equalizer(0, audioSessionId)
            val bands = (0 until eq.numberOfBands).map { i ->
                val range = eq.getBandLevelRange()
                BandInfo(
                    centerHz = eq.getCenterFreq(i.toShort()) / 1000,
                    minMilliBel = range[0].toInt(),
                    maxMilliBel = range[1].toInt()
                )
            }
            eq.release()
            EqualizerCapability.Available(bands)
        } catch (e: Exception) {
            EqualizerCapability.Unsupported
        }
    }
}
