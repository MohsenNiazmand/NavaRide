package com.mnz.navaride.domain.model

data class Playlist(
    val id: Long = 0L,
    val name: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isSmart: Boolean = false
)

data class PlaylistTrack(
    val playlistId: Long,
    val trackId: Long,
    val position: Int
)

