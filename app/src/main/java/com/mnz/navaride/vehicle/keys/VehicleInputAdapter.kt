package com.mnz.navaride.vehicle.keys

import android.view.KeyEvent

enum class VehicleAction { PLAY_PAUSE, NEXT, PREVIOUS, VOLUME_UP, VOLUME_DOWN, NONE }

interface VehicleInputAdapter {
    fun mapKeyEvent(keyCode: Int, event: KeyEvent): VehicleAction
    fun saveMapping(keyCode: Int, action: VehicleAction)
    fun resetMappings()
}
