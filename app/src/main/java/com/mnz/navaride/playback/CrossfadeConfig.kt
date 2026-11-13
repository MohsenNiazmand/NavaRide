package com.mnz.navaride.playback

/**
 * Configuration for crossfade behavior.
 * Actual crossfade is managed at the ExoPlayer level.
 * NOTE: ExoPlayer handles gapless playback natively when tracks are queued in a MediaSource.
 * Full crossfade requires custom AudioProcessor — documented as NOT VERIFIED ON HARDWARE.
 */
data class CrossfadeConfig(
    val enabled: Boolean = false,
    val durationMs: Long = 2000L
)
