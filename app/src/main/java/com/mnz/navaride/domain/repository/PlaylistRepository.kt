package com.mnz.navaride.domain.repository

import com.mnz.navaride.core.result.AppResult
import com.mnz.navaride.domain.model.Playlist
import com.mnz.navaride.domain.model.Track
import kotlinx.coroutines.flow.Flow

interface PlaylistRepository {
    fun observeAllPlaylists(): Flow<List<Playlist>>
    fun observePlaylistTracks(playlistId: Long): Flow<List<Track>>
    suspend fun createPlaylist(name: String): AppResult<Long>
    suspend fun renamePlaylist(playlistId: Long, newName: String): AppResult<Unit>
    suspend fun deletePlaylist(playlistId: Long): AppResult<Unit>
    suspend fun addTrackToPlaylist(playlistId: Long, trackId: Long): AppResult<Unit>
    suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: Long): AppResult<Unit>
}

