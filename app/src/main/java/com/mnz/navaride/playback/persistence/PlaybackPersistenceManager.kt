package com.mnz.navaride.playback.persistence

import com.mnz.navaride.data.local.dao.PlaybackSnapshotDao
import com.mnz.navaride.domain.playback.PlaybackState
import com.mnz.navaride.domain.playback.RepeatMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class PlaybackPersistenceManager(
    private val snapshotDao: PlaybackSnapshotDao
) {

    suspend fun saveSnapshot(
        state: PlaybackState,
        currentIndex: Int,
        lastSourceId: String = "internal_storage"
    ) = withContext(Dispatchers.IO) {
        val entity = PlaybackSnapshotEntity(
            currentTrackUri = state.currentTrackUri,
            positionMs = state.currentPositionMs,
            currentIndex = currentIndex,
            shuffleEnabled = state.shuffleMode,
            repeatMode = state.repeatMode.name,
            lastSourceId = lastSourceId,
            updatedAt = System.currentTimeMillis()
        )
        snapshotDao.saveSnapshot(entity)
    }

    suspend fun updatePositionCheckpoint(positionMs: Long) = withContext(Dispatchers.IO) {
        snapshotDao.updatePosition(positionMs, System.currentTimeMillis())
    }

    suspend fun loadSnapshot(): PlaybackSnapshotEntity? = withContext(Dispatchers.IO) {
        snapshotDao.getSnapshot()
    }
}

