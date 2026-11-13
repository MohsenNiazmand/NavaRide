package com.mnz.navaride.vehicle.ignition

/**
 * OEM-specific ignition/ACC state provider.
 * Default implementation always returns UNKNOWN — real integration requires OEM SDK.
 */
enum class IgnitionState { ON, OFF, ACC, UNKNOWN }

interface IgnitionStateProvider {
    fun getCurrentState(): IgnitionState
}

class DefaultIgnitionStateProvider : IgnitionStateProvider {
    override fun getCurrentState(): IgnitionState = IgnitionState.UNKNOWN
}
