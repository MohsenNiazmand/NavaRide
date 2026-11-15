package com.mnz.navaride.app

import android.content.Context
import com.mnz.navaride.ui.theme.AppTheme

/** Persisted user choices for language and theme. */
class AppSettings(context: Context) {
    private val prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)

    /** "" = system default, otherwise a language tag such as "en" or "fa". */
    var languageTag: String
        get() = prefs.getString("language", "") ?: ""
        set(value) = prefs.edit().putString("language", value).apply()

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
}
