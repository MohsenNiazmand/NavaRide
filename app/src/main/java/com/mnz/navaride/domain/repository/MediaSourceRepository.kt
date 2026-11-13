package com.mnz.navaride.domain.repository

import com.mnz.navaride.core.result.AppResult
import com.mnz.navaride.domain.model.MediaSource
import kotlinx.coroutines.flow.Flow

interface MediaSourceRepository {
    fun observeSources(): Flow<List<MediaSource>>
    suspend fun getSourceById(id: String): AppResult<MediaSource>
    suspend fun addSource(source: MediaSource): AppResult<Unit>
    suspend fun removeSource(sourceId: String): AppResult<Unit>
}
