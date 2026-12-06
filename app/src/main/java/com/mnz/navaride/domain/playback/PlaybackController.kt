package com.mnz.navaride.domain.playback

import com.mnz.navaride.domain.model.Track
import kotlinx.coroutines.flow.StateFlow

interface PlaybackController : LocalPlaybackGate {
    val playbackState: StateFlow<PlaybackState>
    val queue: StateFlow<List<Track>>
    val currentIndex: StateFlow<Int>

    override val isPlaying: Boolean
        get() = playbackState.value.isPlaying

    override fun pauseForSourceSwitch() = pause()

    fun bindSourceCoordinator(coordinator: PlaybackSourceCoordinator) {}

    fun play()
    fun pause()
    override fun playPause()
    fun stop()
    fun seekTo(positionMs: Long)
    fun seekToQueueItem(index: Int, positionMs: Long = 0L)
    override fun skipToNext()
    override fun skipToPrevious()
    fun playTrack(track: Track)
    fun playTracks(tracks: List<Track>, startIndex: Int = 0)
    fun playFolder(allFolderGroups: List<List<Track>>, currentFolderIndex: Int, trackIndexInFolder: Int)
    fun skipToNextFolder() {}
    fun skipToPreviousFolder() {}
    fun removeFromQueue(index: Int)
    fun setShuffle(enabled: Boolean)
    fun setRepeatMode(repeatMode: RepeatMode)
    fun restoreSession()
    fun release()
}
