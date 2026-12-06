package com.mnz.navaride.data.repository

import com.mnz.navaride.core.result.AppException
import com.mnz.navaride.core.result.AppResult
import com.mnz.navaride.data.local.dao.TrackDao
import com.mnz.navaride.data.local.mapper.toDomain
import com.mnz.navaride.domain.model.Track
import com.mnz.navaride.domain.repository.TrackRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class RoomTrackRepository(
    private val trackDao: TrackDao
) : TrackRepository {

    override fun observeAllTracks(): Flow<List<Track>> {
        return trackDao.observeAllTracks()
            .map { list -> list.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)
    }

    override fun observeFavorites(): Flow<List<Track>> {
        return trackDao.observeFavorites()
            .map { list -> list.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)
    }

    override suspend fun getTrackById(id: Long): AppResult<Track> = withContext(Dispatchers.IO) {
        val entity = trackDao.getTrackById(id)
        if (entity != null) {
            AppResult.Success(entity.toDomain())
        } else {
            AppResult.Error(AppException.FileNotFound("Track with id $id not found in database"))
        }
    }

    override suspend fun setFavorite(trackId: Long, isFavorite: Boolean): AppResult<Unit> = withContext(Dispatchers.IO) {
        try {
            trackDao.updateFavorite(trackId, isFavorite)
            AppResult.Success(Unit)
        } catch (e: Exception) {
            AppResult.Error(AppException.DatabaseError("Failed to update favorite status", e))
        }
    }

    override suspend fun incrementPlayCount(trackId: Long): AppResult<Unit> = withContext(Dispatchers.IO) {
        try {
            trackDao.incrementPlayCount(trackId, System.currentTimeMillis())
            AppResult.Success(Unit)
        } catch (e: Exception) {
            AppResult.Error(AppException.DatabaseError("Failed to increment play count", e))
        }
    }

    override suspend fun deleteTrack(trackId: Long): AppResult<Unit> = withContext(Dispatchers.IO) {
        try {
            trackDao.deleteTrackById(trackId)
            AppResult.Success(Unit)
        } catch (e: Exception) {
            AppResult.Error(AppException.DatabaseError("Failed to delete track from database", e))
        }
    }
}
