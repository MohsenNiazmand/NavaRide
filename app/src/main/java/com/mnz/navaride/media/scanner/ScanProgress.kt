package com.mnz.navaride.media.scanner

enum class ScanErrorCode {
    PERMISSION_DENIED,
    QUERY_FAILED,
    CANCELLED,
    UNKNOWN_ERROR
}

data class ScanProgress(
    val isScanning: Boolean = false,
    val isIndexing: Boolean = false,
    val sourceId: String = "",
    val scannedFilesCount: Int = 0,
    val totalFoundCount: Int = 0,
    val currentFileName: String = "",
    val errorSummary: String? = null,
    val errorCode: ScanErrorCode? = null
)


