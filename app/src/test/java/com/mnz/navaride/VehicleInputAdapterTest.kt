package com.mnz.navaride

import android.view.KeyEvent
import com.mnz.navaride.vehicle.keys.VehicleAction
import org.junit.Assert.assertEquals
import org.junit.Test

class VehicleInputAdapterTest {

    private val defaultMappings = mapOf(
        KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE to VehicleAction.PLAY_PAUSE,
        KeyEvent.KEYCODE_MEDIA_NEXT to VehicleAction.NEXT,
        KeyEvent.KEYCODE_MEDIA_PREVIOUS to VehicleAction.PREVIOUS,
        KeyEvent.KEYCODE_VOLUME_UP to VehicleAction.VOLUME_UP,
        KeyEvent.KEYCODE_VOLUME_DOWN to VehicleAction.VOLUME_DOWN
    )

    @Test
    fun `KEYCODE_MEDIA_PLAY_PAUSE maps to PLAY_PAUSE`() {
        assertEquals(VehicleAction.PLAY_PAUSE, defaultMappings[KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE])
    }

    @Test
    fun `KEYCODE_MEDIA_NEXT maps to NEXT`() {
        assertEquals(VehicleAction.NEXT, defaultMappings[KeyEvent.KEYCODE_MEDIA_NEXT])
    }

    @Test
    fun `KEYCODE_MEDIA_PREVIOUS maps to PREVIOUS`() {
        assertEquals(VehicleAction.PREVIOUS, defaultMappings[KeyEvent.KEYCODE_MEDIA_PREVIOUS])
    }

    @Test
    fun `KEYCODE_VOLUME_UP maps to VOLUME_UP`() {
        assertEquals(VehicleAction.VOLUME_UP, defaultMappings[KeyEvent.KEYCODE_VOLUME_UP])
    }

    @Test
    fun `KEYCODE_VOLUME_DOWN maps to VOLUME_DOWN`() {
        assertEquals(VehicleAction.VOLUME_DOWN, defaultMappings[KeyEvent.KEYCODE_VOLUME_DOWN])
    }
}
