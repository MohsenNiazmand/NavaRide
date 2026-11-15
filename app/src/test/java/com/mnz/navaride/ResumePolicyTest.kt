package com.mnz.navaride

import com.mnz.navaride.domain.playback.ActiveAudioSource
import com.mnz.navaride.domain.playback.ResumePolicy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ResumePolicyTest {

    private val baseTime = 1_000_000_000L

    @Test
    fun `auto resume granted when playing intent active, within duration, local source`() {
        assertTrue(
            ResumePolicy.shouldAutoResume(
                wasPlayingIntent = true,
                intentUpdatedAtMs = baseTime - (10 * 60 * 1000L), // 10 minutes ago
                nowMs = baseTime,
                maxDurationMinutes = 30,
                activeSource = ActiveAudioSource.LOCAL,
                autoResumeEnabled = true
            )
        )
    }

    @Test
    fun `auto resume rejected when user intentionally paused`() {
        assertFalse(
            ResumePolicy.shouldAutoResume(
                wasPlayingIntent = false,
                intentUpdatedAtMs = baseTime - (5 * 60 * 1000L),
                nowMs = baseTime,
                maxDurationMinutes = 30,
                activeSource = ActiveAudioSource.LOCAL,
                autoResumeEnabled = true
            )
        )
    }

    @Test
    fun `auto resume rejected when active source is bluetooth`() {
        assertFalse(
            ResumePolicy.shouldAutoResume(
                wasPlayingIntent = true,
                intentUpdatedAtMs = baseTime - (5 * 60 * 1000L),
                nowMs = baseTime,
                maxDurationMinutes = 30,
                activeSource = ActiveAudioSource.BLUETOOTH,
                autoResumeEnabled = true
            )
        )
    }

    @Test
    fun `auto resume rejected when setting is disabled`() {
        assertFalse(
            ResumePolicy.shouldAutoResume(
                wasPlayingIntent = true,
                intentUpdatedAtMs = baseTime - (5 * 60 * 1000L),
                nowMs = baseTime,
                maxDurationMinutes = 30,
                activeSource = ActiveAudioSource.LOCAL,
                autoResumeEnabled = false
            )
        )
    }

    @Test
    fun `auto resume rejected when offline duration exceeds maximum threshold`() {
        assertFalse(
            ResumePolicy.shouldAutoResume(
                wasPlayingIntent = true,
                intentUpdatedAtMs = baseTime - (45 * 60 * 1000L), // 45 minutes ago > 30 minutes
                nowMs = baseTime,
                maxDurationMinutes = 30,
                activeSource = ActiveAudioSource.LOCAL,
                autoResumeEnabled = true
            )
        )
    }

    @Test
    fun `auto resume granted when maxDuration is 0 regardless of long elapsed time`() {
        assertTrue(
            ResumePolicy.shouldAutoResume(
                wasPlayingIntent = true,
                intentUpdatedAtMs = baseTime - (120 * 60 * 1000L), // 2 hours ago
                nowMs = baseTime,
                maxDurationMinutes = 0, // unlimited
                activeSource = ActiveAudioSource.NONE,
                autoResumeEnabled = true
            )
        )
    }
}
