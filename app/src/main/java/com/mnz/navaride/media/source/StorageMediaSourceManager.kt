package com.mnz.navaride.media.source

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.storage.StorageManager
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

class StorageMediaSourceManager(
    private val context: Context
) : MediaSourceRepository {

    private val _sources = MutableStateFlow<List<MediaSource>>(emptyList())
    private val sourcesFlow = _sources.asStateFlow()

    init {
        refreshSources()
    }

    override fun observeSources(): Flow<List<MediaSource>> = sourcesFlow

    override suspend fun getSourceById(id: String): AppResult<MediaSource> {
        val source = _sources.value.find { it.id == id }
        return if (source != null) {
            AppResult.Success(source)
        } else {
            AppResult.Error(AppException.SourceUnavailable("Media source not found with ID: $id"))
        }
    }

    override suspend fun addSource(source: MediaSource): AppResult<Unit> {
        _sources.update { current ->
            if (current.any { it.id == source.id }) {
                current.map { if (it.id == source.id) source else it }
            } else {
                current + source
            }
        }
        return AppResult.Success(Unit)
    }

    override suspend fun removeSource(sourceId: String): AppResult<Unit> {
        val existing = _sources.value.find { it.id == sourceId }
        if (existing?.rootUri != null) {
            releasePersistableUri(Uri.parse(existing.rootUri))
        }
        _sources.update { current -> current.filterNot { it.id == sourceId } }
        return AppResult.Success(Unit)
    }

    fun refreshSources() {
        val detectedSources = mutableListOf<MediaSource>()

        // 1. Internal Storage MediaStore Source
        detectedSources.add(
            MediaSource(
                id = INTERNAL_STORAGE_ID,
                type = SourceType.INTERNAL,
                displayName = "Internal Storage",
                state = SourceState.AVAILABLE
            )
        )

        // 2. Removable storage volumes (USB drives / SD cards)
        val storageManager = context.getSystemService(Context.STORAGE_SERVICE) as? StorageManager
        if (storageManager != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            val volumes = storageManager.storageVolumes
            for (volume in volumes) {
                if (volume.isRemovable) {
                    val volumeId = volume.uuid ?: "removable_${volume.hashCode()}"
                    val description = volume.getDescription(context)
                    val state = when (volume.state) {
                        android.os.Environment.MEDIA_MOUNTED -> SourceState.AVAILABLE
                        android.os.Environment.MEDIA_UNMOUNTED -> SourceState.DISCONNECTED
                        else -> SourceState.UNSUPPORTED
                    }
                    detectedSources.add(
                        MediaSource(
                            id = "usb_$volumeId",
                            type = SourceType.USB,
                            displayName = description,
                            volumeId = volumeId,
                            state = state
                        )
                    )
                }
            }
        }

        // 3. Keep user-added SAF persisted folder sources
        val persistedSources = getPersistedSafSources()
        detectedSources.addAll(persistedSources)

        _sources.value = detectedSources
    }

    fun takePersistableUri(treeUri: Uri, displayName: String): AppResult<MediaSource> {
        return try {
            val takeFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            context.contentResolver.takePersistableUriPermission(treeUri, takeFlags)

            val source = MediaSource(
                id = "saf_${treeUri.hashCode()}",
                type = SourceType.OTHER,
                displayName = displayName,
                rootUri = treeUri.toString(),
                persistedReadPermission = true,
                persistedWritePermission = true,
                state = SourceState.AVAILABLE
            )
            _sources.update { it + source }
            AppResult.Success(source)
        } catch (e: SecurityException) {
            AppResult.Error(AppException.StoragePermissionDenied("Failed to persist URI permission: ${e.message}"))
        } catch (e: Exception) {
            AppResult.Error(AppException.Unknown("Error taking persistable URI: ${e.message}", e))
        }
    }

    private fun releasePersistableUri(treeUri: Uri) {
        try {
            val releaseFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            context.contentResolver.releasePersistableUriPermission(treeUri, releaseFlags)
        } catch (_: SecurityException) {
            // Ignored if permission was already revoked
        }
    }

    private fun getPersistedSafSources(): List<MediaSource> {
        val permissions = context.contentResolver.persistedUriPermissions
        return permissions.map { perm ->
            MediaSource(
                id = "saf_${perm.uri.hashCode()}",
                type = SourceType.OTHER,
                displayName = perm.uri.lastPathSegment ?: "Folder",
                rootUri = perm.uri.toString(),
                persistedReadPermission = perm.isReadPermission,
                persistedWritePermission = perm.isWritePermission,
                state = if (perm.isReadPermission) SourceState.AVAILABLE else SourceState.PERMISSION_REQUIRED
            )
        }
    }

    companion object {
        const val INTERNAL_STORAGE_ID = "internal_storage"
    }
}
