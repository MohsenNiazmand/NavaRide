package com.mnz.navaride

import com.mnz.navaride.data.local.dao.PlaybackSnapshotDao
import com.mnz.navaride.domain.model.Track
import com.mnz.navaride.domain.playback.ActiveAudioSource
import com.mnz.navaride.domain.playback.PlaybackController
import com.mnz.navaride.domain.playback.PlaybackSourceCoordinator
import com.mnz.navaride.domain.playback.PlaybackState
import com.mnz.navaride.domain.playback.RepeatMode
import com.mnz.navaride.playback.persistence.PlaybackPersistenceManager
import com.mnz.navaride.playback.persistence.PlaybackQueueItemEntity
import com.mnz.navaride.playback.persistence.PlaybackSnapshotEntity
import com.mnz.navaride.vehicle.keys.VehicleAction
import com.mnz.navaride.vehicle.power.PowerResumeReceiver
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlinx.coroutines.ExperimentalCoroutinesApi

@OptIn(ExperimentalCoroutinesApi::class)
class PowerResumeReceiverTest {

    private class FakePlaybackSnapshotDao(
        var currentSnapshot: PlaybackSnapshotEntity? = null
    ) : PlaybackSnapshotDao {
        override fun getSnapshot() = currentSnapshot
        override fun saveSnapshot(snapshot: PlaybackSnapshotEntity): Long {
            this.currentSnapshot = snapshot
            return 1L
        }
        override fun updatePosition(positionMs: Long, timestamp: Long): Int {
            currentSnapshot = currentSnapshot?.let { snap ->
                snap.copy(
                    positionMs = positionMs,
                    updatedAt = timestamp,
                    intentUpdatedAt = if (snap.wasPlayingIntent) timestamp else snap.intentUpdatedAt
                )
            }
            return 1
        }
        override fun updatePlaybackIntent(intent: Boolean, timestamp: Long): Int {
            currentSnapshot = currentSnapshot?.copy(wasPlayingIntent = intent, intentUpdatedAt = timestamp)
            return 1
        }
        override fun getQueueItems(): List<PlaybackQueueItemEntity> = emptyList()
        override fun insertQueueItems(items: List<PlaybackQueueItemEntity>) {}
        override fun clearQueueItems() {}
    }

    private class FakePlaybackController : PlaybackController {
        var restoreCalls = 0
        var playCalls = 0

        override val playbackState = MutableStateFlow(PlaybackState())
        override val queue = MutableStateFlow<List<Track>>(emptyList())
        override val currentIndex = MutableStateFlow(0)
        override val isPlaying: Boolean get() = playbackState.value.isPlaying

        override fun play() { playCalls++ }
        override fun pause() {}
        override fun playPause() {}
        override fun stop() {}
        override fun seekTo(positionMs: Long) {}
        override fun seekToQueueItem(index: Int, positionMs: Long) {}
        override fun skipToNext() {}
        override fun skipToPrevious() {}
        override fun playTrack(track: Track) {}
        override fun playTracks(tracks: List<Track>, startIndex: Int) {}
        override fun playFolder(allFolderGroups: List<List<Track>>, currentFolderIndex: Int, trackIndexInFolder: Int) {}
        override fun removeFromQueue(index: Int) {}
        override fun setShuffle(enabled: Boolean) {}
        override fun setRepeatMode(repeatMode: RepeatMode) {}
        override fun restoreSession() { restoreCalls++ }
        override fun release() {}
    }

    private class FakePlaybackSourceCoordinator(
        initialSource: ActiveAudioSource = ActiveAudioSource.NONE,
        var allowAutoResume: Boolean = true
    ) : PlaybackSourceCoordinator {
        val _activeSource = MutableStateFlow(initialSource)
        override val activeSource: StateFlow<ActiveAudioSource> = _activeSource

        override fun onUserRequestsLocalPlayback() {
            _activeSource.value = ActiveAudioSource.LOCAL
        }
        override fun onUserRequestsBluetoothPlayback(): Boolean = true
        override fun onUserTogglesBluetoothPlayback(): Boolean = true
        override fun onLocalPlayingChanged(isPlaying: Boolean, userInitiated: Boolean) {}
        override fun onBluetoothPlayingChanged(isPlaying: Boolean) {}
        override fun onBluetoothDisconnected() {}
        override fun canAutoResumeLocal(): Boolean = allowAutoResume && activeSource.value != ActiveAudioSource.BLUETOOTH
        override fun dispatchVehicleAction(action: VehicleAction): Boolean = false
    }

    private fun createSnapshot(wasPlayingIntent: Boolean, ageMinutesAgo: Long): PlaybackSnapshotEntity {
        val now = System.currentTimeMillis()
        return PlaybackSnapshotEntity(
            currentTrackUri = "content://media/1",
            positionMs = 12000L,
            currentIndex = 0,
            shuffleEnabled = false,
            repeatMode = "ALL",
            lastSourceId = "internal_storage",
            updatedAt = now - (ageMinutesAgo * 60_000L),
            wasPlayingIntent = wasPlayingIntent,
            intentUpdatedAt = now - (ageMinutesAgo * 60_000L)
        )
    }

    @Test
    fun `auto resume succeeds when intent was playing and within max duration window`() = runTest {
        val testDispatcher = UnconfinedTestDispatcher(testScheduler)
        val testScope = TestScope(testDispatcher)
        val receiver = PowerResumeReceiver(delayMs = 0L, scope = testScope)

        val coordinator = FakePlaybackSourceCoordinator(initialSource = ActiveAudioSource.NONE)
        val controller = FakePlaybackController()
        val dao = FakePlaybackSnapshotDao(createSnapshot(wasPlayingIntent = true, ageMinutesAgo = 5))
        val persistence = PlaybackPersistenceManager(dao)

        receiver.executeResumeEvaluation(
            action = "android.intent.action.BOOT_COMPLETED",
            coordinator = coordinator,
            persistence = persistence,
            controller = controller,
            maxDurationMinutes = 30
        )?.join()

        assertEquals(1, controller.restoreCalls)
        assertEquals(1, controller.playCalls)
    }

    @Test
    fun `auto resume denied when user intentionally paused before shutdown`() = runTest {
        val testDispatcher = UnconfinedTestDispatcher(testScheduler)
        val testScope = TestScope(testDispatcher)
        val receiver = PowerResumeReceiver(delayMs = 0L, scope = testScope)

        val coordinator = FakePlaybackSourceCoordinator(initialSource = ActiveAudioSource.NONE)
        val controller = FakePlaybackController()
        val dao = FakePlaybackSnapshotDao(createSnapshot(wasPlayingIntent = false, ageMinutesAgo = 5))
        val persistence = PlaybackPersistenceManager(dao)

        receiver.executeResumeEvaluation(
            action = "android.intent.action.BOOT_COMPLETED",
            coordinator = coordinator,
            persistence = persistence,
            controller = controller,
            maxDurationMinutes = 30
        )?.join()

        assertEquals(0, controller.restoreCalls)
        assertEquals(0, controller.playCalls)
    }

    @Test
    fun `auto resume denied when power off duration exceeds configured window`() = runTest {
        val testDispatcher = UnconfinedTestDispatcher(testScheduler)
        val testScope = TestScope(testDispatcher)
        val receiver = PowerResumeReceiver(delayMs = 0L, scope = testScope)

        val coordinator = FakePlaybackSourceCoordinator(initialSource = ActiveAudioSource.NONE)
        val controller = FakePlaybackController()
        val dao = FakePlaybackSnapshotDao(createSnapshot(wasPlayingIntent = true, ageMinutesAgo = 45))
        val persistence = PlaybackPersistenceManager(dao)

        receiver.executeResumeEvaluation(
            action = "android.intent.action.BOOT_COMPLETED",
            coordinator = coordinator,
            persistence = persistence,
            controller = controller,
            maxDurationMinutes = 30
        )?.join()

        assertEquals(0, controller.restoreCalls)
        assertEquals(0, controller.playCalls)
    }

    @Test
    fun `auto resume aborted if bluetooth is active audio source`() = runTest {
        val testDispatcher = UnconfinedTestDispatcher(testScheduler)
        val testScope = TestScope(testDispatcher)
        val receiver = PowerResumeReceiver(delayMs = 0L, scope = testScope)

        val coordinator = FakePlaybackSourceCoordinator(initialSource = ActiveAudioSource.BLUETOOTH)
        val controller = FakePlaybackController()
        val dao = FakePlaybackSnapshotDao(createSnapshot(wasPlayingIntent = true, ageMinutesAgo = 5))
        val persistence = PlaybackPersistenceManager(dao)

        receiver.executeResumeEvaluation(
            action = "android.intent.action.BOOT_COMPLETED",
            coordinator = coordinator,
            persistence = persistence,
            controller = controller,
            maxDurationMinutes = 30
        )?.join()

        assertEquals(0, controller.restoreCalls)
        assertEquals(0, controller.playCalls)
    }

    @Test
    fun `checkpoint updates keep intentUpdatedAt fresh during long drive before short power off`() = runTest {
        val testDispatcher = UnconfinedTestDispatcher(testScheduler)
        val testScope = TestScope(testDispatcher)
        val receiver = PowerResumeReceiver(delayMs = 0L, scope = testScope)

        val coordinator = FakePlaybackSourceCoordinator(initialSource = ActiveAudioSource.NONE)
        val controller = FakePlaybackController()
        // User pressed play 45 minutes ago, but position checkpoint ran right before shutdown
        val dao = FakePlaybackSnapshotDao(createSnapshot(wasPlayingIntent = true, ageMinutesAgo = 45))
        val persistence = PlaybackPersistenceManager(dao)
        persistence.updatePositionCheckpoint(60_000L)

        receiver.executeResumeEvaluation(
            action = "android.intent.action.ACTION_POWER_CONNECTED",
            coordinator = coordinator,
            persistence = persistence,
            controller = controller,
            maxDurationMinutes = 30
        )?.join()

        assertEquals(1, controller.restoreCalls)
        assertEquals(1, controller.playCalls)
    }
}
