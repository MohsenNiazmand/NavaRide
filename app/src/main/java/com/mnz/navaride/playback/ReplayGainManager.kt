package com.mnz.navaride.playback

/**
 * ReplayGain metadata parsing and gain application.
 * Actual audio session gain adjustment is done via LoudnessEnhancer if supported.
 * NOT VERIFIED ON HARDWARE — requires real device testing.
 */
object ReplayGainManager {
    private const val REFERENCE_LOUDNESS_LUFS = -18f

    /** Parse ReplayGain track gain from metadata string (e.g. "-6.5 dB"). Returns null if not found. */
    fun parseTrackGainDb(replayGainTag: String?): Float? {
        if (replayGainTag.isNullOrBlank()) return null
        return replayGainTag.replace("dB", "", ignoreCase = true).trim().toFloatOrNull()
    }

    /** Clamp gain to safe limits to prevent clipping. */
    fun clampGain(gainDb: Float, maxGainDb: Float = 15f, minGainDb: Float = -15f): Float =
        gainDb.coerceIn(minGainDb, maxGainDb)
}
