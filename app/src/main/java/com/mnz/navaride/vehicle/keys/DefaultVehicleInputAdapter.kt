package com.mnz.navaride.vehicle.keys

import android.content.Context
import android.view.KeyEvent

private const val PREFS_NAME = "vehicle_key_mappings"

class DefaultVehicleInputAdapter(context: Context) : VehicleInputAdapter {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val defaultMappings = mapOf(
        KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE to VehicleAction.PLAY_PAUSE,
        KeyEvent.KEYCODE_MEDIA_NEXT to VehicleAction.NEXT,
        KeyEvent.KEYCODE_MEDIA_PREVIOUS to VehicleAction.PREVIOUS,
        KeyEvent.KEYCODE_VOLUME_UP to VehicleAction.VOLUME_UP,
        KeyEvent.KEYCODE_VOLUME_DOWN to VehicleAction.VOLUME_DOWN
    )

    private val customMappings: MutableMap<Int, VehicleAction> = loadMappings()

    override fun mapKeyEvent(keyCode: Int, event: KeyEvent): VehicleAction {
        return customMappings[keyCode] ?: defaultMappings[keyCode] ?: VehicleAction.NONE
    }

    override fun saveMapping(keyCode: Int, action: VehicleAction) {
        customMappings[keyCode] = action
        prefs.edit().putString("key_$keyCode", action.name).apply()
    }

    override fun resetMappings() {
        customMappings.clear()
        prefs.edit().clear().apply()
    }

    private fun loadMappings(): MutableMap<Int, VehicleAction> {
        val map = mutableMapOf<Int, VehicleAction>()
        prefs.all.forEach { (key, value) ->
            if (key.startsWith("key_")) {
                val keyCode = key.removePrefix("key_").toIntOrNull() ?: return@forEach
                val action = runCatching { VehicleAction.valueOf(value as String) }.getOrNull()
                    ?: return@forEach
                map[keyCode] = action
            }
        }
        return map
    }

    fun getEffectiveMappings(): Map<Int, VehicleAction> = defaultMappings + customMappings
}
