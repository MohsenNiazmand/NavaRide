package com.mnz.navaride.app.startup

import android.content.Context
import android.content.SharedPreferences

class StartupPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("startup_prefs", Context.MODE_PRIVATE)

    var autoResume: Boolean
        get() = prefs.getBoolean("auto_resume", true)
        set(value) = prefs.edit().putBoolean("auto_resume", value).apply()

    var resumeLastTrack: Boolean
        get() = prefs.getBoolean("resume_last_track", true)
        set(value) = prefs.edit().putBoolean("resume_last_track", value).apply()

    var startupFadeIn: Boolean
        get() = prefs.getBoolean("startup_fade_in", false)
        set(value) = prefs.edit().putBoolean("startup_fade_in", value).apply()

    var lastSourceId: String?
        get() = prefs.getString("last_source_id", null)
        set(value) = prefs.edit().putString("last_source_id", value).apply()
}
