package com.mnz.navaride

import com.mnz.navaride.audio.effects.EqPreset
import org.junit.Assert.assertNotNull
import org.junit.Test

class EqPresetTest {

    @Test
    fun `all presets have non-null nameKey`() {
        EqPreset.values().forEach { preset ->
            assertNotNull("nameKey for $preset should not be null", preset.nameKey)
        }
    }

    @Test
    fun `all presets have non-empty nameKey`() {
        EqPreset.values().forEach { preset ->
            assert(preset.nameKey.isNotEmpty()) { "nameKey for $preset should not be empty" }
        }
    }

    @Test
    fun `preset count is 11`() {
        assert(EqPreset.values().size == 11)
    }
}
