package com.mnz.navaride.audio.visualizer

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Latest spectrum levels (0..1 per band) produced inside the player's audio pipeline. */
object VisualizerBus {
    const val BANDS = 32

    /** True only while the Home visualizer is actively visible on screen. */
    @Volatile
    var enabled: Boolean = false

    /** Target analysis rate in Hz, driven by PerformanceProfile (e.g. 15 in Lite, 30 in Full). */
    @Volatile
    var targetFps: Int = 30

    private val _levels = MutableStateFlow(FloatArray(BANDS))
    val levels: StateFlow<FloatArray> = _levels.asStateFlow()

    fun publish(levels: FloatArray) {
        _levels.value = levels
    }
}
