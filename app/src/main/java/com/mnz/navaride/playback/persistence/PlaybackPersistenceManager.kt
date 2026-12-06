package com.mnz.navaride.playback.persistence

import com.mnz.navaride.data.local.dao.PlaybackSnapshotDao
import com.mnz.navaride.domain.model.Track
import com.mnz.navaride.domain.playback.PlaybackState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class PlaybackPersistenceManager(
    private val snapshotDao: PlaybackSnapshotDao
) {
    @Volatile
    private var lastSavedQueueUris: List<String>? = null

    suspend fun saveSnapshot(
        state: PlaybackState,
        queue: List<Track>,
        currentIndex: Int,
        lastSourceId: String = "internal_storage",
        wasPlayingIntent: Boolean? = null
    ) = withContext(Dispatchers.IO) {
        val existing = if (wasPlayingIntent == null) snapshotDao.getSnapshot() else null
        val intent = wasPlayingIntent ?: existing?.wasPlayingIntent ?: false
        val now = System.currentTimeMillis()
        val intentTime = if (wasPlayingIntent != null || (intent && state.isPlaying)) {
            now
        } else {
            existing?.intentUpdatedAt ?: now
        }

        val entity = PlaybackSnapshotEntity(
            currentTrackUri = state.currentTrackUri ?: queue.getOrNull(currentIndex)?.contentUri,
            positionMs = state.currentPositionMs,
            currentIndex = currentIndex,
            shuffleEnabled = state.shuffleMode,
            repeatMode = state.repeatMode.name,
            lastSourceId = lastSourceId,
            updatedAt = System.currentTimeMillis(),
            wasPlayingIntent = intent,
            intentUpdatedAt = intentTime
        )

        val currentUris = queue.map { it.contentUri }
        if (lastSavedQueueUris == currentUris) {
            // Fast path: queue unchanged -> write 1 metadata row instead of rewriting thousands of queue rows
            snapshotDao.saveSnapshot(entity)
        } else {
            val queueItems = queue.mapIndexed { index, track ->
                PlaybackQueueItemEntity(
                    queueIndex = index,
                    trackUri = track.contentUri,
                    sourceId = track.sourceId
                )
            }
            snapshotDao.saveSnapshotWithQueue(entity, queueItems)
            lastSavedQueueUris = currentUris
        }
    }

    suspend fun updatePlaybackIntent(wasPlayingIntent: Boolean) = withContext(Dispatchers.IO) {
        snapshotDao.updatePlaybackIntent(wasPlayingIntent, System.currentTimeMillis())
    }

    suspend fun updatePositionCheckpoint(positionMs: Long) = withContext(Dispatchers.IO) {
        if (positionMs > 0) {
            snapshotDao.updatePosition(positionMs, System.currentTimeMillis())
        }
    }

    suspend fun loadSnapshot(): PlaybackSnapshotEntity? = withContext(Dispatchers.IO) {
        snapshotDao.getSnapshot()
    }

    suspend fun loadQueueItems(): List<PlaybackQueueItemEntity> = withContext(Dispatchers.IO) {
        snapshotDao.getQueueItems()
    }
}
