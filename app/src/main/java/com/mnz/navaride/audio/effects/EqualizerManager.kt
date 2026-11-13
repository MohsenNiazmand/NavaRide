package com.mnz.navaride.audio.effects

import android.content.Context
import android.media.audiofx.Equalizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.ln

/**
 * Manages the system equalizer bound to the player's audio session.
 * Band levels and the active preset are exposed as flows so the UI always mirrors the device.
 */
class EqualizerManager(context: Context? = null) {

    private val prefs = context?.getSharedPreferences("eq_prefs", Context.MODE_PRIVATE)

    private var equalizer: Equalizer? = null

    private val _capability = MutableStateFlow<EqualizerCapability>(EqualizerCapability.Unsupported)
    val capability: StateFlow<EqualizerCapability> = _capability.asStateFlow()

    private val _bandLevels = MutableStateFlow<List<Int>>(emptyList())
    val bandLevels: StateFlow<List<Int>> = _bandLevels.asStateFlow()

    private val _preset = MutableStateFlow(EqPreset.FLAT)
    val preset: StateFlow<EqPreset> = _preset.asStateFlow()

    fun init(sessionId: Int) {
        releaseEffect()
        try {
            val eq = Equalizer(0, sessionId)
            val range = eq.bandLevelRange
            val bands = (0 until eq.numberOfBands).map { i ->
                BandInfo(
                    centerHz = eq.getCenterFreq(i.toShort()) / 1000,
                    minMilliBel = range[0].toInt(),
                    maxMilliBel = range[1].toInt()
                )
            }
            eq.enabled = true
            equalizer = eq
            _capability.value = EqualizerCapability.Available(bands)
            _bandLevels.value = bands.indices.map { eq.getBandLevel(it.toShort()).toInt() }
            val saved = prefs?.getString(KEY_LAST_PRESET, null)
                ?.let { name -> EqPreset.values().firstOrNull { it.name == name } }
            applyPreset(saved ?: EqPreset.FLAT)
        } catch (e: Exception) {
            equalizer = null
            _capability.value = EqualizerCapability.Unsupported
            _bandLevels.value = emptyList()
        }
    }

    fun applyPreset(preset: EqPreset) {
        val bands = (_capability.value as? EqualizerCapability.Available)?.bands ?: return
        val gains = when (preset) {
            EqPreset.CUSTOM_1, EqPreset.CUSTOM_2 -> loadCustom(preset, bands.size)
            else -> resampleGains(PRESET_GAINS[preset] ?: IntArray(PRESET_REFERENCE_HZ.size), bands.map { it.centerHz })
        }
        applyLevels(gains.toList())
        _preset.value = preset
        prefs?.edit()?.putString(KEY_LAST_PRESET, preset.name)?.apply()
    }

    fun setBandGain(band: Int, gainMilliBel: Int) {
        val bands = (_capability.value as? EqualizerCapability.Available)?.bands ?: return
        if (band !in bands.indices) return
        val levels = _bandLevels.value.toMutableList()
        if (band !in levels.indices) return
        levels[band] = gainMilliBel.coerceIn(bands[band].minMilliBel, bands[band].maxMilliBel)
        applyLevels(levels)
        val slot = if (_preset.value == EqPreset.CUSTOM_2) EqPreset.CUSTOM_2 else EqPreset.CUSTOM_1
        _preset.value = slot
        prefs?.edit()
            ?.putString(slot.name, levels.joinToString(","))
            ?.putString(KEY_LAST_PRESET, slot.name)
            ?.apply()
    }

    /** Restores flat bands on the device and in the UI state. */
    fun reset() = applyPreset(EqPreset.FLAT)

    private fun applyLevels(levels: List<Int>) {
        val eq = equalizer ?: return
        val bands = (_capability.value as? EqualizerCapability.Available)?.bands ?: return
        try {
            levels.forEachIndexed { i, mb ->
                if (i < bands.size) {
                    eq.setBandLevel(i.toShort(), mb.coerceIn(bands[i].minMilliBel, bands[i].maxMilliBel).toShort())
                }
            }
            _bandLevels.value = bands.indices.map { eq.getBandLevel(it.toShort()).toInt() }
        } catch (e: Exception) {
            _capability.value = EqualizerCapability.Unsupported
        }
    }

    private fun loadCustom(preset: EqPreset, bandCount: Int): IntArray {
        val saved = prefs?.getString(preset.name, null)?.split(",")?.mapNotNull { it.toIntOrNull() }
        return if (saved != null && saved.size == bandCount) saved.toIntArray() else IntArray(bandCount)
    }

    fun releaseEffect() {
        try { equalizer?.release() } catch (_: Exception) {}
        equalizer = null
    }

    companion object {
        private const val KEY_LAST_PRESET = "last_preset"

        /** Center frequencies (Hz) the preset gain tables below are defined for. */
        val PRESET_REFERENCE_HZ = listOf(60, 230, 910, 3600, 14000)

        val PRESET_GAINS: Map<EqPreset, IntArray> = mapOf(
            EqPreset.FLAT       to intArrayOf(0, 0, 0, 0, 0),
            EqPreset.POP        to intArrayOf(-100, 200, 400, 200, -100),
            EqPreset.ROCK       to intArrayOf(400, 200, -100, 200, 400),
            EqPreset.JAZZ       to intArrayOf(200, 100, 0, 200, 300),
            EqPreset.CLASSICAL  to intArrayOf(500, 300, -200, 300, 400),
            EqPreset.HIPHOP     to intArrayOf(500, 300, 0, -100, 200),
            EqPreset.ELECTRONIC to intArrayOf(400, 100, -100, 200, 400),
            EqPreset.VOCAL      to intArrayOf(-200, 0, 400, 300, 100),
            EqPreset.ACOUSTIC   to intArrayOf(400, 300, 100, 300, 200)
        )

        /**
         * Maps preset gains (defined at [PRESET_REFERENCE_HZ]) onto the device's real band centers
         * using linear interpolation on a log-frequency axis. Values outside the range are clamped
         * to the nearest reference gain.
         */
        fun resampleGains(source: IntArray, deviceCenterHz: List<Int>): IntArray {
            val ref = PRESET_REFERENCE_HZ
            return IntArray(deviceCenterHz.size) { i ->
                val hz = deviceCenterHz[i].coerceAtLeast(1)
                when {
                    hz <= ref.first() -> source.first()
                    hz >= ref.last() -> source.last()
                    else -> {
                        val upper = ref.indexOfFirst { it >= hz }
                        val lower = upper - 1
                        val t = (ln(hz.toDouble()) - ln(ref[lower].toDouble())) /
                            (ln(ref[upper].toDouble()) - ln(ref[lower].toDouble()))
                        Math.round(source[lower] + (source[upper] - source[lower]) * t).toInt()
                    }
                }
            }
        }
    }
}
