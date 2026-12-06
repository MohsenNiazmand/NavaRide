package com.mnz.navaride.app

import android.content.Context
import com.mnz.navaride.core.perf.PerformanceMode
import com.mnz.navaride.core.perf.VisualizerQuality
import com.mnz.navaride.ui.theme.AppTheme

/** Persisted user choices for language and theme. */
class AppSettings(context: Context) {
    private val prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)

    /** "" = system default, otherwise a language tag such as "en" or "fa". */
    var languageTag: String
        get() = cachedLanguageTag ?: (prefs.getString("language", "") ?: "").also { cachedLanguageTag = it }
        set(value) {
            cachedLanguageTag = value
            prefs.edit().putString("language", value).apply()
        }

    companion object {
        @Volatile
        private var cachedLanguageTag: String? = null

        /** Fast path for Activity.attachBaseContext() avoiding redundant SharedPreferences disk reads. */
        fun readLanguageTag(context: Context): String {
            return cachedLanguageTag ?: AppSettings(context).languageTag
        }
    }

    var theme: AppTheme
        get() = runCatching { AppTheme.valueOf(prefs.getString("theme", AppTheme.DARK.name)!!) }
            .getOrDefault(AppTheme.DARK)
        set(value) = prefs.edit().putString("theme", value.name).apply()

    var isLeftHandDrive: Boolean
        get() = prefs.getBoolean("is_left_hand_drive", true)
        set(value) = prefs.edit().putBoolean("is_left_hand_drive", value).apply()

    var continuousFolderPlayback: Boolean
        get() = prefs.getBoolean("continuous_folder_playback", true)
        set(value) = prefs.edit().putBoolean("continuous_folder_playback", value).apply()

    var oemBtPackage: String
        get() = prefs.getString("oem_bt_package", "") ?: ""
        set(value) = prefs.edit().putString("oem_bt_package", value.trim()).apply()

    var lastFullScanAt: Long
        get() = prefs.getLong("last_full_scan_at", 0L)
        set(value) = prefs.edit().putLong("last_full_scan_at", value).apply()

    var lastScanGeneration: Long
        get() = prefs.getLong("last_scan_generation", -1L)
        set(value) = prefs.edit().putLong("last_scan_generation", value).apply()

    var lastIndexerAt: Long
        get() = prefs.getLong("last_indexer_at", 0L)
        set(value) = prefs.edit().putLong("last_indexer_at", value).apply()

    var customPowerActions: Set<String>
        get() = prefs.getStringSet("custom_power_actions", emptySet()) ?: emptySet()
        set(value) = prefs.edit().putStringSet("custom_power_actions", value).apply()

    var hasSeenHomeGestureGuide: Boolean
        get() = prefs.getBoolean("has_seen_home_gesture_guide", false)
        set(value) = prefs.edit().putBoolean("has_seen_home_gesture_guide", value).apply()

    var gestureSwipeTrackEnabled: Boolean
        get() = prefs.getBoolean("gesture_swipe_track_enabled", true)
        set(value) = prefs.edit().putBoolean("gesture_swipe_track_enabled", value).apply()

    var gestureTwoFingerVolumeEnabled: Boolean
        get() = prefs.getBoolean("gesture_two_finger_volume_enabled", true)
        set(value) = prefs.edit().putBoolean("gesture_two_finger_volume_enabled", value).apply()

    var gestureTwoFingerFolderEnabled: Boolean
        get() = prefs.getBoolean("gesture_two_finger_folder_enabled", true)
        set(value) = prefs.edit().putBoolean("gesture_two_finger_folder_enabled", value).apply()

    var gestureDoubleTapPlayPauseEnabled: Boolean
        get() = prefs.getBoolean("gesture_double_tap_play_pause_enabled", true)
        set(value) = prefs.edit().putBoolean("gesture_double_tap_play_pause_enabled", value).apply()

    var gestureTwoFingerSeekEnabled: Boolean
        get() = prefs.getBoolean("gesture_two_finger_seek_enabled", true)
        set(value) = prefs.edit().putBoolean("gesture_two_finger_seek_enabled", value).apply()

    var perfHudEnabled: Boolean
        get() = prefs.getBoolean("perf_hud_enabled", false)
        set(value) = prefs.edit().putBoolean("perf_hud_enabled", value).apply()

    var performanceMode: PerformanceMode
        get() = runCatching {
            PerformanceMode.valueOf(prefs.getString("performance_mode", PerformanceMode.AUTO.name)!!)
        }.getOrDefault(PerformanceMode.AUTO)
        set(value) = prefs.edit().putString("performance_mode", value.name).apply()

    var visualizerQuality: VisualizerQuality
        get() = runCatching {
            VisualizerQuality.valueOf(prefs.getString("visualizer_quality", VisualizerQuality.AUTO.name)!!)
        }.getOrDefault(VisualizerQuality.AUTO)
        set(value) = prefs.edit().putString("visualizer_quality", value.name).apply()
}
