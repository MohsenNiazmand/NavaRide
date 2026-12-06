package com.mnz.navaride.playback.controller

import android.content.ComponentName
import android.content.Context
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import com.mnz.navaride.app.AppSettings
import com.mnz.navaride.app.startup.StartupPreferences
import com.mnz.navaride.core.log.BtLog
import com.mnz.navaride.domain.model.Track
import com.mnz.navaride.domain.playback.ActiveAudioSource
import com.mnz.navaride.domain.playback.PlaybackController
import com.mnz.navaride.domain.playback.PlaybackSourceCoordinator
import com.mnz.navaride.domain.playback.PlaybackState
import com.mnz.navaride.domain.playback.RepeatMode
import com.mnz.navaride.domain.playback.ResumePolicy
import com.mnz.navaride.domain.repository.TrackRepository
import com.mnz.navaride.feature.library.groupByFolder
import com.mnz.navaride.playback.persistence.PlaybackPersistenceManager
import com.mnz.navaride.playback.service.PlaybackService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class Media3PlaybackController(
    private val context: Context,
    private val coroutineScope: CoroutineScope,
    private val persistenceManager: PlaybackPersistenceManager? = null,
    private val trackRepository: TrackRepository? = null,
    private val autoResume: () -> Boolean = { true },
    private val startupPreferences: StartupPreferences? = null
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

    private var playCountIncrementedForCurrentTrack = false
    private var consecutiveErrorCount = 0

    @Volatile
    private var sourceCoordinator: PlaybackSourceCoordinator? = null

    @Volatile
    private var lastUserPlayRequestMs: Long = 0L

    @Volatile
    private var isRestoring: Boolean = false

    @Volatile
    private var pendingPlayAfterRestore: Boolean = false

    @Volatile
    private var userExplicitlyPausedSinceStart: Boolean = false

    private data class FolderPlaybackContext(
        val allFolderGroups: List<List<Track>>,
        var currentFolderIndex: Int
    )

    private var folderContext: FolderPlaybackContext? = null

    override fun bindSourceCoordinator(coordinator: PlaybackSourceCoordinator) {
        this.sourceCoordinator = coordinator
    }

    private fun startPlaybackAsUser(controller: MediaController) {
        lastUserPlayRequestMs = System.currentTimeMillis()
        val wasBtActive = sourceCoordinator?.activeSource?.value == ActiveAudioSource.BLUETOOTH
        sourceCoordinator?.onUserRequestsLocalPlayback()
        if (wasBtActive) {
            coroutineScope.launch {
                delay(300L)
                lastUserPlayRequestMs = System.currentTimeMillis()
                controller.play()
            }
        } else {
            controller.play()
        }
    }

    override fun pauseForSourceSwitch() {
        lastUserPlayRequestMs = 0L
        val controller = mediaController
        if (controller != null) {
            controller.playWhenReady = false
            controller.pause()
            updateStateFromPlayer(controller)
        } else {
            _playbackState.update { it.copy(isPlaying = false) }
        }
        saveSnapshot(wasPlayingIntent = false)
    }

    /**
     * "Off" is not a selectable play order: normal and shuffle loop the whole list, so playback
     * wraps from the last track back to the first instead of stopping.
     */
    private fun enforceLoopingPlayOrder(player: Player) {
        if (player.repeatMode == Player.REPEAT_MODE_OFF) player.repeatMode = Player.REPEAT_MODE_ALL
    }

    private val playerListener = object : Player.Listener {
        override fun onRepeatModeChanged(repeatMode: Int) {
            mediaController?.let { enforceLoopingPlayOrder(it) }
        }

        override fun onEvents(player: Player, events: Player.Events) {
            updateStateFromPlayer(player)
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            val userInitiated = (System.currentTimeMillis() - lastUserPlayRequestMs) < 2500L
            sourceCoordinator?.onLocalPlayingChanged(isPlaying, userInitiated = userInitiated)
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val controller = mediaController ?: return
            _currentIndex.update { controller.currentMediaItemIndex }
            playCountIncrementedForCurrentTrack = false
            saveSnapshot()

            if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT && controller.repeatMode != Player.REPEAT_MODE_ONE) {
                val fContext = folderContext
                val isContinuous = AppSettings(this@Media3PlaybackController.context).continuousFolderPlayback
                if (fContext != null && isContinuous && fContext.allFolderGroups.size > 1) {
                    advanceToNextFolder()
                }
            }
        }

        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            val reasonName = when (reason) {
                Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST -> "USER_REQUEST"
                Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_FOCUS_LOSS -> "AUDIO_FOCUS_LOSS"
                Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_BECOMING_NOISY -> "AUDIO_BECOMING_NOISY"
                Player.PLAY_WHEN_READY_CHANGE_REASON_REMOTE -> "REMOTE"
                Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM -> "END_OF_MEDIA_ITEM"
                Player.PLAY_WHEN_READY_CHANGE_REASON_SUPPRESSED_TOO_LONG -> "SUPPRESSED_TOO_LONG"
                else -> "OTHER($reason)"
            }
            BtLog.audio("LocalPlayer onPlayWhenReadyChanged: playWhenReady=$playWhenReady reason=$reasonName")

            if (reason == Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_FOCUS_LOSS && !playWhenReady) {
                // R7: Pin playWhenReady=false on audio focus loss so ExoPlayer never auto-resumes
                // over or after a Bluetooth A2DP Sink session without explicit user interaction.
                lastUserPlayRequestMs = 0L
                mediaController?.let { ctrl ->
                    val pos = ctrl.currentPosition.coerceAtLeast(0L)
                    if (pos > 0L) {
                        coroutineScope.launch { persistenceManager?.updatePositionCheckpoint(pos) }
                    }
                    if (ctrl.playWhenReady) ctrl.playWhenReady = false
                    ctrl.pause()
                }
            } else if (reason == Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_BECOMING_NOISY && !playWhenReady) {
                val pos = mediaController?.currentPosition?.coerceAtLeast(0L) ?: 0L
                if (pos > 0L) {
                    coroutineScope.launch { persistenceManager?.updatePositionCheckpoint(pos) }
                }
            } else if (playWhenReady) {
                val userInitiated = (System.currentTimeMillis() - lastUserPlayRequestMs) < 2500L
                if (!userInitiated && sourceCoordinator?.canAutoResumeLocal() == false) {
                    BtLog.audio("LocalPlayer[R7]: Blocking non-user playWhenReady=true while Bluetooth is active")
                    pauseForSourceSwitch()
                }
            }
        }

        override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
            BtLog.e("LocalPlayer onPlayerError: ${error.errorCodeName}", error)
            consecutiveErrorCount++
            _playbackState.update { it.copy(errorMessage = error.localizedMessage) }

            if (consecutiveErrorCount < 3 && hasNextMediaItem()) {
                skipToNext()
            } else {
                pause()
            }
        }

        override fun onPlaybackStateChanged(playbackStateInt: Int) {
            BtLog.audio("LocalPlayer onPlaybackStateChanged: state=$playbackStateInt")
            if (playbackStateInt == Player.STATE_READY) {
                consecutiveErrorCount = 0
            } else if (playbackStateInt == Player.STATE_ENDED) {
                val fContext = folderContext
                val isContinuous = AppSettings(this@Media3PlaybackController.context).continuousFolderPlayback
                if (fContext != null && isContinuous && fContext.allFolderGroups.size > 1) {
                    advanceToNextFolder()
                }
            }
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
                enforceLoopingPlayOrder(controller)
                updateStateFromPlayer(controller)
                startProgressTracker()
                startInitialSession()
            } catch (e: Exception) {
                _playbackState.update { it.copy(errorMessage = e.localizedMessage) }
            }
        }, MoreExecutors.directExecutor())
    }

    private fun hasNextMediaItem(): Boolean {
        return mediaController?.hasNextMediaItem() == true || _currentIndex.value < _queue.value.size - 1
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

    @Volatile private var uiVisible = true
    @Volatile private var uiTickIntervalMs = 500L

    fun setUiVisible(visible: Boolean) {
        val wasHidden = !uiVisible
        uiVisible = visible
        if (visible && wasHidden) {
            val controller = mediaController ?: return
            val pos = controller.currentPosition.coerceAtLeast(0L)
            val dur = controller.duration.coerceAtLeast(0L)
            _playbackState.update { it.copy(currentPositionMs = pos, durationMs = dur) }
        }
    }

    fun setLiteMode(isLite: Boolean) {
        uiTickIntervalMs = if (isLite) 1_000L else 500L
    }

    private fun startProgressTracker() {
        progressUpdateJob?.cancel()
        progressUpdateJob = coroutineScope.launch {
            var elapsedSinceCheckpointMs = 0L
            while (isActive) {
                val visible = uiVisible
                val stepMs = if (visible) uiTickIntervalMs else 5_000L
                val controller = mediaController
                if (controller != null && controller.isPlaying) {
                    val pos = controller.currentPosition.coerceAtLeast(0L)
                    val dur = controller.duration.coerceAtLeast(0L)

                    if (visible) {
                        _playbackState.update {
                            it.copy(
                                currentPositionMs = pos,
                                durationMs = dur
                            )
                        }
                    }

                    // Increment play count if threshold passed (30s or 50% of track)
                    if (!playCountIncrementedForCurrentTrack && (pos >= 30_000L || (dur > 0 && pos >= dur / 2))) {
                        playCountIncrementedForCurrentTrack = true
                        incrementCurrentTrackPlayCount()
                    }

                    // Periodic position checkpoint every 10 seconds
                    elapsedSinceCheckpointMs += stepMs
                    if (elapsedSinceCheckpointMs >= 10_000L) {
                        elapsedSinceCheckpointMs = 0L
                        persistenceManager?.updatePositionCheckpoint(pos)
                    }
                }
                delay(stepMs)
            }
        }
    }

    private fun incrementCurrentTrackPlayCount() {
        val currentTrack = _queue.value.getOrNull(_currentIndex.value) ?: return
        coroutineScope.launch {
            trackRepository?.incrementPlayCount(currentTrack.id)
        }
    }

    private fun saveSnapshot(wasPlayingIntent: Boolean? = null) {
        val pm = persistenceManager ?: return
        val state = _playbackState.value
        val queueList = _queue.value
        val index = _currentIndex.value
        coroutineScope.launch {
            pm.saveSnapshot(state, queueList, index, wasPlayingIntent = wasPlayingIntent)
        }
    }

    override fun restoreSession() {
        val controller = mediaController
        if (_queue.value.isNotEmpty() && controller != null && controller.mediaItemCount > 0) {
            return
        }
        coroutineScope.launch { tryRestore() }
    }

    /** Restores the saved session when enabled, otherwise gets the first library track ready. */
    private fun startInitialSession() {
        coroutineScope.launch {
            val snapshot = persistenceManager?.loadSnapshot()
            val wasPlayingIntent = snapshot?.wasPlayingIntent ?: false
            val intentTime = snapshot?.intentUpdatedAt ?: 0L
            val maxMins = startupPreferences?.autoResumeMaxDurationMinutes ?: 30
            val enabled = (startupPreferences?.autoResume == true || startupPreferences?.autoResumeOnPower == true) || autoResume()
            val source = sourceCoordinator?.activeSource?.value ?: ActiveAudioSource.NONE
            val shouldPlay = ResumePolicy.shouldAutoResume(
                wasPlayingIntent = wasPlayingIntent,
                intentUpdatedAtMs = intentTime,
                nowMs = System.currentTimeMillis(),
                maxDurationMinutes = maxMins,
                activeSource = source,
                autoResumeEnabled = enabled
            ) && (sourceCoordinator?.canAutoResumeLocal() ?: true)

            val restored = tryRestore()
            if (restored) {
                if (shouldPlay && !userExplicitlyPausedSinceStart) {
                    BtLog.audio("InitialSession: Auto-resuming playback based on ResumePolicy")
                    mediaController?.let { startPlaybackAsUser(it) }
                }
            } else {
                prepareDefaultQueue()
            }
        }
    }

    private suspend fun tryRestore(): Boolean {
        val pm = persistenceManager ?: return false
        val repo = trackRepository ?: return false
        isRestoring = true
        try {
            val snapshot = pm.loadSnapshot() ?: return false
            val queueItems = pm.loadQueueItems()
            if (queueItems.isEmpty()) return false

            val allTracks = repo.observeAllTracks().firstOrNull() ?: emptyList()
            val trackMap = allTracks.associateBy { it.contentUri }

            val restoredQueue = queueItems.mapNotNull { item -> trackMap[item.trackUri] }
            if (restoredQueue.isEmpty()) return false

            val restoredIndex = snapshot.currentIndex.coerceIn(restoredQueue.indices)
            val restoredPosition = snapshot.positionMs

            _queue.value = restoredQueue
            _currentIndex.value = restoredIndex

            val controller = mediaController ?: return false
            val mediaItems = restoredQueue.map { it.toMediaItem() }

            controller.playWhenReady = false
            controller.setMediaItems(mediaItems, restoredIndex, restoredPosition)
            controller.prepare()
            if (pendingPlayAfterRestore) {
                pendingPlayAfterRestore = false
                startPlaybackAsUser(controller)
            }
            return true
        } finally {
            isRestoring = false
        }
    }

    /**
     * On a first launch there is nothing to restore: wait for the library to get its first
     * tracks and load the whole list into the player, ready to play (but not playing).
     */
    @OptIn(FlowPreview::class)
    private suspend fun prepareDefaultQueue() {
        val repo = trackRepository ?: return
        val tracks = repo.observeAllTracks()
            .filter { it.isNotEmpty() }
            .debounce(500)
            .first()
        val controller = mediaController ?: return
        // The user may have started playing something while the first scan was running.
        if (_queue.value.isNotEmpty() || controller.mediaItemCount > 0) return
        _queue.value = tracks
        _currentIndex.value = 0
        val firstTrack = tracks.firstOrNull()
        if (firstTrack != null) {
            _playbackState.update {
                it.copy(
                    currentTrackUri = firstTrack.contentUri,
                    title = firstTrack.title,
                    artist = firstTrack.artist,
                    album = firstTrack.album,
                    durationMs = firstTrack.durationMs
                )
            }
        }
        controller.playWhenReady = false
        controller.setMediaItems(tracks.map { it.toMediaItem() }, 0, 0L)
        controller.prepare()
    }

    override fun play() {
        val controller = mediaController
        if (controller == null || isRestoring) {
            pendingPlayAfterRestore = true
            saveSnapshot(wasPlayingIntent = true)
            return
        }
        startPlaybackAsUser(controller)
        saveSnapshot(wasPlayingIntent = true)
    }

    override fun pause() {
        userExplicitlyPausedSinceStart = true
        pendingPlayAfterRestore = false
        mediaController?.let {
            it.playWhenReady = false
            it.pause()
        }
        saveSnapshot(wasPlayingIntent = false)
    }

    override fun playPause() {
        val controller = mediaController ?: return
        if (controller.isPlaying || controller.playWhenReady) {
            userExplicitlyPausedSinceStart = true
            pendingPlayAfterRestore = false
            controller.playWhenReady = false
            controller.pause()
            saveSnapshot(wasPlayingIntent = false)
        } else {
            userExplicitlyPausedSinceStart = false
            startPlaybackAsUser(controller)
            saveSnapshot(wasPlayingIntent = true)
        }
    }

    override fun stop() {
        mediaController?.stop()
        saveSnapshot(wasPlayingIntent = false)
    }

    override fun seekTo(positionMs: Long) {
        mediaController?.seekTo(positionMs)
        saveSnapshot()
    }

    override fun seekToQueueItem(index: Int, positionMs: Long) {
        val controller = mediaController ?: return
        if (index in _queue.value.indices) {
            _currentIndex.value = index
            controller.seekTo(index, positionMs)
            saveSnapshot()
        }
    }

    override fun skipToNext() {
        val fContext = folderContext
        val controller = mediaController
        val isContinuous = AppSettings(context).continuousFolderPlayback
        if (fContext != null && isContinuous && fContext.allFolderGroups.size > 1 && controller != null) {
            val timeline = controller.currentTimeline
            val isLastInOrder = if (!timeline.isEmpty) {
                val nextIdx = timeline.getNextWindowIndex(
                    controller.currentMediaItemIndex,
                    Player.REPEAT_MODE_OFF,
                    controller.shuffleModeEnabled
                )
                nextIdx == C.INDEX_UNSET
            } else {
                controller.currentMediaItemIndex >= _queue.value.size - 1
            }
            if (isLastInOrder) {
                advanceToNextFolder()
                return
            }
        }
        mediaController?.seekToNextMediaItem()
        saveSnapshot()
    }

    override fun skipToPrevious() {
        val fContext = folderContext
        val controller = mediaController
        val isContinuous = AppSettings(context).continuousFolderPlayback
        if (fContext != null && isContinuous && fContext.allFolderGroups.size > 1 && controller != null) {
            val timeline = controller.currentTimeline
            val isFirstInOrder = if (!timeline.isEmpty) {
                val prevIdx = timeline.getPreviousWindowIndex(
                    controller.currentMediaItemIndex,
                    Player.REPEAT_MODE_OFF,
                    controller.shuffleModeEnabled
                )
                prevIdx == C.INDEX_UNSET
            } else {
                controller.currentMediaItemIndex == 0
            }
            if (isFirstInOrder && controller.currentPosition < 3000L) {
                advanceToPreviousFolder()
                return
            }
        }
        mediaController?.seekToPreviousMediaItem()
        saveSnapshot()
    }

    private fun advanceToNextFolder() {
        val fContext = folderContext ?: return
        var nextIdx = (fContext.currentFolderIndex + 1) % fContext.allFolderGroups.size
        var attempts = 0
        while (fContext.allFolderGroups[nextIdx].isEmpty() && attempts < fContext.allFolderGroups.size) {
            nextIdx = (nextIdx + 1) % fContext.allFolderGroups.size
            attempts++
        }
        val nextTracks = fContext.allFolderGroups[nextIdx]
        if (nextTracks.isEmpty()) return
        fContext.currentFolderIndex = nextIdx

        playTracksInternal(nextTracks, 0, resetFolderContext = false)
    }

    private fun advanceToPreviousFolder() {
        val fContext = folderContext ?: return
        var prevIdx = if (fContext.currentFolderIndex > 0) fContext.currentFolderIndex - 1 else fContext.allFolderGroups.size - 1
        var attempts = 0
        while (fContext.allFolderGroups[prevIdx].isEmpty() && attempts < fContext.allFolderGroups.size) {
            prevIdx = if (prevIdx > 0) prevIdx - 1 else fContext.allFolderGroups.size - 1
            attempts++
        }
        val prevTracks = fContext.allFolderGroups[prevIdx]
        if (prevTracks.isEmpty()) return
        fContext.currentFolderIndex = prevIdx

        playTracksInternal(prevTracks, 0, resetFolderContext = false)
    }

    override fun playTrack(track: Track) {
        playTracks(listOf(track), 0)
    }

    override fun playTracks(tracks: List<Track>, startIndex: Int) {
        playTracksInternal(tracks, startIndex, resetFolderContext = true)
    }

    override fun playFolder(
        allFolderGroups: List<List<Track>>,
        currentFolderIndex: Int,
        trackIndexInFolder: Int
    ) {
        if (allFolderGroups.isEmpty() || currentFolderIndex !in allFolderGroups.indices) return
        folderContext = FolderPlaybackContext(allFolderGroups, currentFolderIndex)
        val folderTracks = allFolderGroups[currentFolderIndex]
        playTracksInternal(folderTracks, trackIndexInFolder, resetFolderContext = false)
    }

    override fun skipToNextFolder() {
        val fContext = folderContext
        if (fContext != null && fContext.allFolderGroups.size > 1) {
            advanceToNextFolder()
            return
        }
        jumpFolderFromLibrary(forward = true)
    }

    override fun skipToPreviousFolder() {
        val fContext = folderContext
        if (fContext != null && fContext.allFolderGroups.size > 1) {
            advanceToPreviousFolder()
            return
        }
        jumpFolderFromLibrary(forward = false)
    }

    /**
     * When playback wasn't started from the Folders tab, dynamically resolves the folder groups
     * from the library, locates the current track's folder, and jumps to the adjacent folder.
     */
    private fun jumpFolderFromLibrary(forward: Boolean) {
        val repo = trackRepository ?: return
        coroutineScope.launch {
            val allTracks = repo.observeAllTracks().firstOrNull().orEmpty()
            val groups = groupByFolder(allTracks).map { it.tracks }.filter { it.isNotEmpty() }
            if (groups.size <= 1) return@launch
            val currentUri = _playbackState.value.currentTrackUri
            val curFolderIdx = groups.indexOfFirst { folder ->
                folder.any { it.contentUri == currentUri }
            }.coerceAtLeast(0)
            val targetIdx = if (forward) {
                (curFolderIdx + 1) % groups.size
            } else {
                if (curFolderIdx > 0) curFolderIdx - 1 else groups.size - 1
            }
            folderContext = FolderPlaybackContext(groups, targetIdx)
            playTracksInternal(groups[targetIdx], 0, resetFolderContext = false)
        }
    }

    private fun playTracksInternal(tracks: List<Track>, startIndex: Int, resetFolderContext: Boolean) {
        if (resetFolderContext) {
            folderContext = null
        }
        val controller = mediaController
        if (controller == null) {
            sourceCoordinator?.onUserRequestsLocalPlayback()
            return
        }
        if (isSameQueue(_queue.value.map { it.contentUri }, tracks) &&
            controller.mediaItemCount == tracks.size
        ) {
            _currentIndex.value = startIndex
            controller.seekToDefaultPosition(startIndex)
            controller.prepare()
            startPlaybackAsUser(controller)
            saveSnapshot(wasPlayingIntent = true)
            return
        }
        _queue.value = tracks
        _currentIndex.value = startIndex
        val mediaItems = tracks.map { it.toMediaItem() }

        controller.setMediaItems(mediaItems, startIndex, 0L)
        controller.prepare()
        startPlaybackAsUser(controller)
        saveSnapshot(wasPlayingIntent = true)
    }

    override fun removeFromQueue(index: Int) {
        if (index in _queue.value.indices) {
            _queue.update { list -> list.filterIndexed { i, _ -> i != index } }
            mediaController?.removeMediaItem(index)
            saveSnapshot()
        }
    }

    override fun setShuffle(enabled: Boolean) {
        mediaController?.shuffleModeEnabled = enabled
        saveSnapshot()
    }

    override fun setRepeatMode(repeatMode: RepeatMode) {
        val mode = when (repeatMode) {
            RepeatMode.OFF -> Player.REPEAT_MODE_OFF
            RepeatMode.ONE -> Player.REPEAT_MODE_ONE
            RepeatMode.ALL -> Player.REPEAT_MODE_ALL
        }
        mediaController?.repeatMode = mode
        saveSnapshot()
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
            .setAlbumArtist(albumArtist)
            .setTrackNumber(trackNumber)
            .setGenre(genre)
            .build()

        return MediaItem.Builder()
            .setMediaId(contentUri)
            .setUri(contentUri)
            .setMediaMetadata(metadata)
            .build()
    }
}

/** True when [newTracks] has exactly the same URIs in the same order as [currentUris]. */
internal fun isSameQueue(currentUris: List<String>, newTracks: List<Track>): Boolean {
    if (currentUris.size != newTracks.size) return false
    for (i in currentUris.indices) {
        if (currentUris[i] != newTracks[i].contentUri) return false
    }
    return true
}
