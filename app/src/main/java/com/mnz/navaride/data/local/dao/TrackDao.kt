package com.mnz.navaride.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.mnz.navaride.data.local.entity.FolderRuleEntity
import com.mnz.navaride.data.local.entity.TrackEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackDao {

    @Query("SELECT * FROM tracks ORDER BY title COLLATE NOCASE ASC")
    fun observeAllTracks(): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks WHERE isFavorite = 1 ORDER BY title COLLATE NOCASE ASC")
    fun observeFavorites(): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks WHERE id = :id LIMIT 1")
    fun getTrackById(id: Long): TrackEntity?

    @Query("SELECT * FROM tracks WHERE contentUri = :uri LIMIT 1")
    fun getTrackByUri(uri: String): TrackEntity?

    @Query("SELECT * FROM tracks WHERE sourceId = :sourceId AND contentUri = :uri LIMIT 1")
    fun getTrackByUriAndSource(sourceId: String, uri: String): TrackEntity?

    @Query("UPDATE tracks SET title = :title, artist = :artist, album = :album, albumArtist = :albumArtist, genre = :genre, year = :year, trackNumber = :trackNumber, discNumber = :discNumber, durationMs = :durationMs, mimeType = :mimeType, sizeBytes = :sizeBytes, modifiedAt = :modifiedAt, albumArtCacheKey = :albumArtCacheKey WHERE id = :id")
    fun updateTrackMetadata(
        id: Long,
        title: String,
        artist: String,
        album: String,
        albumArtist: String,
        genre: String,
        year: Int?,
        trackNumber: Int?,
        discNumber: Int?,
        durationMs: Long,
        mimeType: String,
        sizeBytes: Long,
        modifiedAt: Long,
        albumArtCacheKey: String?
    ): Int



    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertTrack(track: TrackEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertTracks(tracks: List<TrackEntity>): List<Long>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun insertTracksIgnore(tracks: List<TrackEntity>): List<Long>

    @Update
    fun updateTrack(track: TrackEntity): Int

    @Update
    fun updateTracks(tracks: List<TrackEntity>): Int

    @Query("DELETE FROM tracks WHERE sourceId = :sourceId AND contentUri IN (:uris)")
    fun deleteTracksByUris(sourceId: String, uris: List<String>): Int

    @Query("DELETE FROM playlist_tracks WHERE trackId NOT IN (SELECT id FROM tracks)")
    fun purgeOrphanedPlaylistTracks(): Int

    @Query("UPDATE tracks SET isFavorite = :isFavorite WHERE id = :trackId")
    fun updateFavorite(trackId: Long, isFavorite: Boolean): Int

    @Query("UPDATE tracks SET playCount = playCount + 1, lastPlayedAt = :timestamp WHERE id = :trackId")
    fun incrementPlayCount(trackId: Long, timestamp: Long): Int

    @Query("DELETE FROM tracks WHERE id = :trackId")
    fun deleteTrackById(trackId: Long): Int

    @Query("DELETE FROM tracks WHERE contentUri = :uri")
    fun deleteTrackByUri(uri: String): Int

    @Query("DELETE FROM tracks WHERE sourceId = :sourceId")
    fun deleteTracksBySourceId(sourceId: String): Int

    @Query("SELECT contentUri FROM tracks WHERE sourceId = :sourceId")
    fun getUrisBySourceId(sourceId: String): List<String>

    @Query("SELECT * FROM tracks WHERE sourceId = :sourceId")
    fun getTracksBySourceId(sourceId: String): List<TrackEntity>

    // Folder rules
    @Query("SELECT * FROM folder_rules")
    fun observeFolderRules(): Flow<List<FolderRuleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertFolderRule(rule: FolderRuleEntity): Long

    @Query("DELETE FROM folder_rules WHERE folderPath = :path")
    fun deleteFolderRule(path: String): Int
}
