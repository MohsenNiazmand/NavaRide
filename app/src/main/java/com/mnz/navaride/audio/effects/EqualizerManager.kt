package com.mnz.navaride.audio.effects

import android.content.Context
import androidx.media3.common.util.UnstableApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * State holder for the 10-band software equalizer. Band levels (in millibel, 100 = 1 dB) and the
 * active preset are exposed as flows, and every change is pushed to [processor], which runs
 * inside the player's audio pipeline.
 */
@androidx.annotation.OptIn(UnstableApi::class)
class EqualizerManager(context: Context? = null) {

    private val prefs = context?.getSharedPreferences("eq_prefs", Context.MODE_PRIVATE)

    val processor = SoftwareEqProcessor()

    private val bands = EqBands.CENTERS.map {
        BandInfo(centerHz = it, minMilliBel = EqBands.MIN_MILLIBEL, maxMilliBel = EqBands.MAX_MILLIBEL)
    }

    private val _capability = MutableStateFlow<EqualizerCapability>(EqualizerCapability.Available(bands))
    val capability: StateFlow<EqualizerCapability> = _capability.asStateFlow()

    private val _bandLevels = MutableStateFlow(List(EqBands.COUNT) { 0 })
    val bandLevels: StateFlow<List<Int>> = _bandLevels.asStateFlow()

    private val _preset = MutableStateFlow(EqPreset.FLAT)
    val preset: StateFlow<EqPreset> = _preset.asStateFlow()

    private val _balanceFader = MutableStateFlow(BalanceFaderState())
    val balanceFader: StateFlow<BalanceFaderState> = _balanceFader.asStateFlow()

    init {
        val saved = prefs?.getString(KEY_LAST_PRESET, null)
            ?.let { name -> EqPreset.values().firstOrNull { it.name == name } }
        applyPreset(saved ?: EqPreset.FLAT)

        val savedBalance = prefs?.getFloat(KEY_BALANCE, 0f)?.coerceIn(-1f, 1f) ?: 0f
        val savedFader = prefs?.getFloat(KEY_FADER, 0f)?.coerceIn(-1f, 1f) ?: 0f
        pushBalanceFader(savedBalance, savedFader, persist = false)
    }

    fun applyPreset(preset: EqPreset) {
        val levels = when (preset) {
            EqPreset.CUSTOM_1, EqPreset.CUSTOM_2 -> loadCustom(preset)
            else -> PRESET_GAINS[preset]?.toList() ?: List(EqBands.COUNT) { 0 }
        }
        push(levels)
        _preset.value = preset
        prefs?.edit()?.putString(KEY_LAST_PRESET, preset.name)?.apply()
    }

    fun setBandGain(band: Int, gainMilliBel: Int) {
        if (band !in 0 until EqBands.COUNT) return
        val levels = _bandLevels.value.toMutableList()
        levels[band] = gainMilliBel.coerceIn(EqBands.MIN_MILLIBEL, EqBands.MAX_MILLIBEL)
        push(levels)
        val slot = if (_preset.value == EqPreset.CUSTOM_2) EqPreset.CUSTOM_2 else EqPreset.CUSTOM_1
        _preset.value = slot
        prefs?.edit()
            ?.putString(slot.name, levels.joinToString(","))
            ?.putString(KEY_LAST_PRESET, slot.name)
            ?.apply()
    }

    /** Back to flat bands in both the sound and the UI state. */
    fun reset() = applyPreset(EqPreset.FLAT)

    fun setBalanceFader(balance: Float, fader: Float) {
        pushBalanceFader(balance.coerceIn(-1f, 1f), fader.coerceIn(-1f, 1f), persist = true)
    }

    fun nudgeBalanceFader(deltaBalance: Float, deltaFader: Float) {
        val current = _balanceFader.value
        val nextBalance = ((current.balance + deltaBalance) * 10f).let { kotlin.math.round(it) / 10f }.coerceIn(-1f, 1f)
        val nextFader = ((current.fader + deltaFader) * 10f).let { kotlin.math.round(it) / 10f }.coerceIn(-1f, 1f)
        pushBalanceFader(nextBalance, nextFader, persist = true)
    }

    fun resetBalanceFader() {
        pushBalanceFader(0f, 0f, persist = true)
    }

    private fun pushBalanceFader(balance: Float, fader: Float, persist: Boolean) {
        val state = BalanceFaderState(balance = balance, fader = fader)
        _balanceFader.value = state
        processor.setBalanceFader(balance, fader)
        if (persist) {
            prefs?.edit()
                ?.putFloat(KEY_BALANCE, balance)
                ?.putFloat(KEY_FADER, fader)
                ?.apply()
        }
    }

    private fun push(levels: List<Int>) {
        _bandLevels.value = levels
        processor.setGains(FloatArray(EqBands.COUNT) { levels[it] / 100f })
    }

    private fun loadCustom(preset: EqPreset): List<Int> {
        val saved = prefs?.getString(preset.name, null)?.split(",")?.mapNotNull { it.toIntOrNull() }
        return if (saved != null && saved.size == EqBands.COUNT) saved else List(EqBands.COUNT) { 0 }
    }

    companion object {
        private const val KEY_LAST_PRESET = "last_preset"
        private const val KEY_BALANCE = "sound_balance"
        private const val KEY_FADER = "sound_fader"

        /** Preset gains in millibel for the bands in [EqBands.CENTERS]. */
        val PRESET_GAINS: Map<EqPreset, IntArray> = mapOf(
            EqPreset.FLAT       to dbToMb(0, 0, 0, 0, 0, 0, 0, 0, 0, 0),
            EqPreset.POP        to dbToMb(-1, 2, 4, 5, 3, 0, -1, -1, -1, -1),
            EqPreset.ROCK       to dbToMb(5, 4, 3, 1, -1, -1, 1, 3, 4, 5),
            EqPreset.JAZZ       to dbToMb(4, 3, 1, 2, -2, -2, 0, 1, 3, 4),
            EqPreset.CLASSICAL  to dbToMb(4, 3, 2, 2, -1, -1, 0, 2, 3, 3),
            EqPreset.HIPHOP     to dbToMb(6, 5, 2, 3, -1, -1, 2, -1, 2, 3),
            EqPreset.ELECTRONIC to dbToMb(5, 4, 1, 0, -2, 2, 1, 1, 4, 5),
            EqPreset.VOCAL      to dbToMb(-2, -3, -3, 1, 4, 4, 3, 1, 0, -1),
            EqPreset.ACOUSTIC   to dbToMb(4, 4, 3, 1, 2, 2, 3, 4, 3, 2)
        )

        private fun dbToMb(vararg db: Int) = IntArray(db.size) { db[it] * 100 }
    }
}
