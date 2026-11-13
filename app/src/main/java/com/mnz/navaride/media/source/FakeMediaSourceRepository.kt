package com.mnz.navaride.media.source

import com.mnz.navaride.core.result.AppException
import com.mnz.navaride.core.result.AppResult
import com.mnz.navaride.domain.model.MediaSource
import com.mnz.navaride.domain.model.SourceState
import com.mnz.navaride.domain.model.SourceType
import com.mnz.navaride.domain.repository.MediaSourceRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class FakeMediaSourceRepository(
    initialSources: List<MediaSource> = listOf(
        MediaSource(
            id = "internal_test",
            type = SourceType.INTERNAL,
            displayName = "Internal Storage",
            state = SourceState.AVAILABLE
        ),
        MediaSource(
            id = "usb_test",
            type = SourceType.USB,
            displayName = "USB Flash Drive",
            volumeId = "1234-5678",
            state = SourceState.AVAILABLE
        )
    )
) : MediaSourceRepository {

    private val _sources = MutableStateFlow(initialSources)

    override fun observeSources(): Flow<List<MediaSource>> = _sources.asStateFlow()

    override suspend fun getSourceById(id: String): AppResult<MediaSource> {
        val item = _sources.value.find { it.id == id }
        return if (item != null) {
            AppResult.Success(item)
        } else {
            AppResult.Error(AppException.SourceUnavailable("Source $id not found"))
        }
    }

    override suspend fun addSource(source: MediaSource): AppResult<Unit> {
        _sources.update { it + source }
        return AppResult.Success(Unit)
    }

    override suspend fun removeSource(sourceId: String): AppResult<Unit> {
        _sources.update { list -> list.filterNot { it.id == sourceId } }
        return AppResult.Success(Unit)
    }

    fun setSourceState(sourceId: String, newState: SourceState) {
        _sources.update { list ->
            list.map { if (it.id == sourceId) it.copy(state = newState) else it }
        }
    }
}
