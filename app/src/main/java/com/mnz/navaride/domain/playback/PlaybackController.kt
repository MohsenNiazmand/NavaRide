package com.mnz.navaride.domain.playback

import com.mnz.navaride.domain.model.Track
import kotlinx.coroutines.flow.StateFlow

interface PlaybackController {
    val playbackState: StateFlow<PlaybackState>
    val queue: StateFlow<List<Track>>
    val currentIndex: StateFlow<Int>

    fun play()
    fun pause()
    fun playPause()
    fun stop()
    fun seekTo(positionMs: Long)
    fun seekToQueueItem(index: Int, positionMs: Long = 0L)
    fun skipToNext()
    fun skipToPrevious()
    fun playTrack(track: Track)
    fun playTracks(tracks: List<Track>, startIndex: Int = 0)
    fun addToQueue(track: Track)
    fun playNext(track: Track)
    fun removeFromQueue(index: Int)
    fun moveQueueItem(fromIndex: Int, toIndex: Int)
    fun clearQueue()
    fun setShuffle(enabled: Boolean)
    fun setRepeatMode(repeatMode: RepeatMode)
    fun restoreSession()
    fun release()
}
