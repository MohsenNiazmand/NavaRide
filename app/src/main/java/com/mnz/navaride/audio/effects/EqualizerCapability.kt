package com.mnz.navaride.audio.effects

data class BandInfo(val centerHz: Int, val minMilliBel: Int, val maxMilliBel: Int)

sealed class EqualizerCapability {
    object Unsupported : EqualizerCapability()
    data class Available(val bands: List<BandInfo>) : EqualizerCapability()
}
