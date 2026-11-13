package com.mnz.navaride.domain.playback

import com.mnz.navaride.domain.model.Track
import kotlinx.coroutines.flow.StateFlow

interface PlaybackController {
    val playbackState: StateFlow<PlaybackState>

    fun play()
    fun pause()
    fun playPause()
    fun stop()
    fun seekTo(positionMs: Long)
    fun skipToNext()
    fun skipToPrevious()
    fun playTrack(track: Track)
    fun playTracks(tracks: List<Track>, startIndex: Int = 0)
    fun setShuffle(enabled: Boolean)
    fun setRepeatMode(repeatMode: RepeatMode)
    fun release()
}
