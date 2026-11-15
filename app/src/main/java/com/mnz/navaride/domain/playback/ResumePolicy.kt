package com.mnz.navaride.domain.playback

object ResumePolicy {
    /**
     * Determines whether auto-resume should proceed upon app launch or vehicle power restoration.
     *
     * @param wasPlayingIntent Whether the player was intentionally in playing state when last recorded.
     * @param intentUpdatedAtMs Timestamp when the playback intent was last recorded.
     * @param nowMs Current wall-clock time in milliseconds.
     * @param maxDurationMinutes Maximum allowed age in minutes for auto-resume (0 or negative means unlimited).
     * @param activeSource Current audio source reported by PlaybackSourceCoordinator.
     * @param autoResumeEnabled Whether the auto-resume preference is toggled ON.
     */
    fun shouldAutoResume(
        wasPlayingIntent: Boolean,
        intentUpdatedAtMs: Long,
        nowMs: Long,
        maxDurationMinutes: Int,
        activeSource: ActiveAudioSource,
        autoResumeEnabled: Boolean
    ): Boolean {
        if (!autoResumeEnabled) return false
        if (!wasPlayingIntent) return false
        if (activeSource == ActiveAudioSource.BLUETOOTH) return false

        if (maxDurationMinutes > 0 && intentUpdatedAtMs > 0L) {
            val maxAgeMs = maxDurationMinutes * 60 * 1000L
            val ageMs = (nowMs - intentUpdatedAtMs).coerceAtLeast(0L)
            if (ageMs > maxAgeMs) return false
        }

        return true
    }
}
