package com.mnz.navaride.playback.controller

import android.content.ComponentName
import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import com.mnz.navaride.domain.model.Track
import com.mnz.navaride.domain.playback.PlaybackController
import com.mnz.navaride.domain.playback.PlaybackState
import com.mnz.navaride.domain.playback.RepeatMode
import com.mnz.navaride.playback.service.PlaybackService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class Media3PlaybackController(
    private val context: Context,
    private val coroutineScope: CoroutineScope
) : PlaybackController {

    private val _playbackState = MutableStateFlow(PlaybackState())
    override val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    private val _queue = MutableStateFlow<List<Track>>(emptyList())
    override val queue: StateFlow<List<Track>> = _queue.asStateFlow()

    private val _currentIndex = MutableStateFlow(0)
    override val currentIndex: StateFlow<Int> = _currentIndex.asStateFlow()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var progressUpdateJob: Job? = null

    private val playerListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            updateStateFromPlayer(player)
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val controller = mediaController ?: return
            _currentIndex.update { controller.currentMediaItemIndex }
        }

        override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
            _playbackState.update { it.copy(errorMessage = error.localizedMessage) }
        }
    }

    init {
        initController()
    }

    private fun initController() {
        val sessionToken = SessionToken(
            context,
            ComponentName(context, PlaybackService::class.java)
        )
        val future = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture = future
        future.addListener({
            try {
                val controller = future.get()
                mediaController = controller
                controller.addListener(playerListener)
                updateStateFromPlayer(controller)
                startProgressTracker()
            } catch (e: Exception) {
                _playbackState.update { it.copy(errorMessage = e.localizedMessage) }
            }
        }, MoreExecutors.directExecutor())
    }

    private fun updateStateFromPlayer(player: Player) {
        val currentMediaItem = player.currentMediaItem
        val metadata = currentMediaItem?.mediaMetadata
        val repeat = when (player.repeatMode) {
            Player.REPEAT_MODE_ONE -> RepeatMode.ONE
            Player.REPEAT_MODE_ALL -> RepeatMode.ALL
            else -> RepeatMode.OFF
        }

        _currentIndex.update { player.currentMediaItemIndex }

        _playbackState.update {
            it.copy(
                currentTrackUri = currentMediaItem?.mediaId,
                title = metadata?.title?.toString() ?: "",
                artist = metadata?.artist?.toString() ?: "",
                album = metadata?.albumTitle?.toString() ?: "",
                isPlaying = player.isPlaying,
                isLoading = player.playbackState == Player.STATE_BUFFERING,
                currentPositionMs = player.currentPosition.coerceAtLeast(0L),
                durationMs = player.duration.coerceAtLeast(0L),
                shuffleMode = player.shuffleModeEnabled,
                repeatMode = repeat,
                hasNext = player.hasNextMediaItem(),
                hasPrevious = player.hasPreviousMediaItem(),
                errorMessage = null
            )
        }
    }

    private fun startProgressTracker() {
        progressUpdateJob?.cancel()
        progressUpdateJob = coroutineScope.launch {
            while (isActive) {
                val controller = mediaController
                if (controller != null && controller.isPlaying) {
                    _playbackState.update {
                        it.copy(
                            currentPositionMs = controller.currentPosition.coerceAtLeast(0L),
                            durationMs = controller.duration.coerceAtLeast(0L)
                        )
                    }
                }
                delay(500)
            }
        }
    }

    override fun play() {
        mediaController?.play()
    }

    override fun pause() {
        mediaController?.pause()
    }

    override fun playPause() {
        val controller = mediaController ?: return
        if (controller.isPlaying) controller.pause() else controller.play()
    }

    override fun stop() {
        mediaController?.stop()
    }

    override fun seekTo(positionMs: Long) {
        mediaController?.seekTo(positionMs)
    }

    override fun skipToNext() {
        mediaController?.seekToNextMediaItem()
    }

    override fun skipToPrevious() {
        mediaController?.seekToPreviousMediaItem()
    }

    override fun playTrack(track: Track) {
        playTracks(listOf(track), 0)
    }

    override fun playTracks(tracks: List<Track>, startIndex: Int) {
        _queue.value = tracks
        _currentIndex.value = startIndex
        val controller = mediaController ?: return
        val mediaItems = tracks.map { it.toMediaItem() }

        controller.setMediaItems(mediaItems, startIndex, 0L)
        controller.prepare()
        controller.play()
    }

    override fun addToQueue(track: Track) {
        _queue.update { it + track }
        mediaController?.addMediaItem(track.toMediaItem())
    }

    override fun playNext(track: Track) {
        val nextIdx = (_currentIndex.value + 1).coerceAtMost(_queue.value.size)
        _queue.update { list ->
            list.toMutableList().apply { add(nextIdx, track) }
        }
        mediaController?.addMediaItem(nextIdx, track.toMediaItem())
    }

    override fun removeFromQueue(index: Int) {
        if (index in _queue.value.indices) {
            _queue.update { list -> list.filterIndexed { i, _ -> i != index } }
            mediaController?.removeMediaItem(index)
        }
    }

    override fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val list = _queue.value.toMutableList()
        if (fromIndex in list.indices && toIndex in list.indices) {
            val item = list.removeAt(fromIndex)
            list.add(toIndex, item)
            _queue.value = list
            mediaController?.moveMediaItem(fromIndex, toIndex)
        }
    }

    override fun clearQueue() {
        _queue.value = emptyList()
        _currentIndex.value = 0
        mediaController?.clearMediaItems()
        mediaController?.stop()
    }

    override fun setShuffle(enabled: Boolean) {
        mediaController?.shuffleModeEnabled = enabled
    }

    override fun setRepeatMode(repeatMode: RepeatMode) {
        val mode = when (repeatMode) {
            RepeatMode.OFF -> Player.REPEAT_MODE_OFF
            RepeatMode.ONE -> Player.REPEAT_MODE_ONE
            RepeatMode.ALL -> Player.REPEAT_MODE_ALL
        }
        mediaController?.repeatMode = mode
    }

    override fun release() {
        progressUpdateJob?.cancel()
        mediaController?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        mediaController = null
        controllerFuture = null
    }

    private fun Track.toMediaItem(): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(title.ifEmpty { displayName })
            .setArtist(artist)
            .setAlbumTitle(album)
            .build()

        return MediaItem.Builder()
            .setMediaId(contentUri)
            .setUri(contentUri)
            .setMediaMetadata(metadata)
            .build()
    }
}
