package com.mnz.navaride.domain.repository

import com.mnz.navaride.core.result.AppResult
import com.mnz.navaride.domain.model.Track
import kotlinx.coroutines.flow.Flow

interface TrackRepository {
    fun observeAllTracks(): Flow<List<Track>>
    fun observeFavorites(): Flow<List<Track>>
    suspend fun getTrackById(id: Long): AppResult<Track>
    suspend fun setFavorite(trackId: Long, isFavorite: Boolean): AppResult<Unit>
    suspend fun incrementPlayCount(trackId: Long): AppResult<Unit>
    suspend fun deleteTrack(trackId: Long): AppResult<Unit>
}
