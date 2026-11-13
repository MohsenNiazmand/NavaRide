package com.mnz.navaride.domain.model

data class MediaSource(
    val id: String,
    val type: SourceType,
    val displayName: String,
    val volumeId: String? = null,
    val rootUri: String? = null,
    val persistedReadPermission: Boolean = false,
    val persistedWritePermission: Boolean = false,
    val state: SourceState = SourceState.AVAILABLE,
    val lastScannedAt: Long? = null
)

enum class SourceState { AVAILABLE, DISCONNECTED, UNSUPPORTED, PERMISSION_REQUIRED }
