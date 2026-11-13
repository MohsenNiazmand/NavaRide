package com.mnz.navaride

import com.mnz.navaride.vehicle.ignition.DefaultIgnitionStateProvider
import com.mnz.navaride.vehicle.ignition.IgnitionState
import org.junit.Assert.assertEquals
import org.junit.Test

class StartupPreferencesTest {

    @Test
    fun `IgnitionState enum has expected values`() {
        val values = IgnitionState.values()
        assert(values.contains(IgnitionState.ON))
        assert(values.contains(IgnitionState.OFF))
        assert(values.contains(IgnitionState.ACC))
        assert(values.contains(IgnitionState.UNKNOWN))
    }

    @Test
    fun `DefaultIgnitionStateProvider returns UNKNOWN`() {
        val provider = DefaultIgnitionStateProvider()
        assertEquals(IgnitionState.UNKNOWN, provider.getCurrentState())
    }
}
