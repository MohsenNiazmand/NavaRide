package com.mnz.navaride.domain.playback

data class PlaybackState(
    val currentTrackId: Long? = null,
    val currentTrackUri: String? = null,
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val isPlaying: Boolean = false,
    val isLoading: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleMode: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val hasNext: Boolean = false,
    val hasPrevious: Boolean = false,
    val errorMessage: String? = null
)

enum class RepeatMode {
    OFF,
    ONE,
    ALL
}
