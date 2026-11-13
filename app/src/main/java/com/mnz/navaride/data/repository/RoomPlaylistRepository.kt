package com.mnz.navaride.data.repository

import com.mnz.navaride.core.result.AppException
import com.mnz.navaride.core.result.AppResult
import com.mnz.navaride.data.local.dao.PlaylistDao
import com.mnz.navaride.data.local.entity.PlaylistEntity
import com.mnz.navaride.data.local.entity.PlaylistTrackEntity
import com.mnz.navaride.data.local.mapper.toDomain
import com.mnz.navaride.domain.model.Playlist
import com.mnz.navaride.domain.model.Track
import com.mnz.navaride.domain.repository.PlaylistRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class RoomPlaylistRepository(
    private val playlistDao: PlaylistDao
) : PlaylistRepository {

    override fun observeAllPlaylists(): Flow<List<Playlist>> {
        return playlistDao.observeAllPlaylists().map { list ->
            list.map {
                Playlist(
                    id = it.id,
                    name = it.name,
                    createdAt = it.createdAt,
                    updatedAt = it.updatedAt,
                    isSmart = it.isSmart
                )
            }
        }
    }

    override fun observePlaylistTracks(playlistId: Long): Flow<List<Track>> {
        return playlistDao.observeTracksForPlaylist(playlistId).map { list ->
            list.map { it.toDomain() }
        }
    }

    override suspend fun createPlaylist(name: String): AppResult<Long> = withContext(Dispatchers.IO) {
        try {
            val entity = PlaylistEntity(name = name)
            val id = playlistDao.insertPlaylist(entity)
            AppResult.Success(id)
        } catch (e: Exception) {
            AppResult.Error(AppException.DatabaseError("Failed to create playlist", e))
        }
    }

    override suspend fun renamePlaylist(playlistId: Long, newName: String): AppResult<Unit> = withContext(Dispatchers.IO) {
        try {
            playlistDao.renamePlaylist(playlistId, newName, System.currentTimeMillis())
            AppResult.Success(Unit)
        } catch (e: Exception) {
            AppResult.Error(AppException.DatabaseError("Failed to rename playlist", e))
        }
    }

    override suspend fun deletePlaylist(playlistId: Long): AppResult<Unit> = withContext(Dispatchers.IO) {
        try {
            playlistDao.deletePlaylistTracks(playlistId)
            playlistDao.deletePlaylist(playlistId)
            AppResult.Success(Unit)
        } catch (e: Exception) {
            AppResult.Error(AppException.DatabaseError("Failed to delete playlist", e))
        }
    }

    override suspend fun addTrackToPlaylist(playlistId: Long, trackId: Long): AppResult<Unit> = withContext(Dispatchers.IO) {
        try {
            val nextPos = playlistDao.getNextPosition(playlistId)
            playlistDao.insertPlaylistTrack(PlaylistTrackEntity(playlistId, trackId, nextPos))
            AppResult.Success(Unit)
        } catch (e: Exception) {
            AppResult.Error(AppException.DatabaseError("Failed to add track to playlist", e))
        }
    }

    override suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: Long): AppResult<Unit> = withContext(Dispatchers.IO) {
        try {
            playlistDao.removeTrackFromPlaylist(playlistId, trackId)
            AppResult.Success(Unit)
        } catch (e: Exception) {
            AppResult.Error(AppException.DatabaseError("Failed to remove track from playlist", e))
        }
    }
}

