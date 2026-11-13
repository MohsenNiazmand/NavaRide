package com.mnz.navaride.audio.visualizer

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Latest spectrum levels (0..1 per band) produced inside the player's audio pipeline. */
object VisualizerBus {
    const val BANDS = 32
    private val _levels = MutableStateFlow(FloatArray(BANDS))
    val levels: StateFlow<FloatArray> = _levels.asStateFlow()

    fun publish(levels: FloatArray) {
        _levels.value = levels
    }
}
