package com.mnz.navaride.core.result

sealed class AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>()
    data class Error(val exception: AppException) : AppResult<Nothing>()
}

sealed class AppException(message: String, cause: Throwable? = null) : Exception(message, cause) {
    class StoragePermissionDenied(message: String = "Storage permission denied") : AppException(message)
    class FileNotFound(message: String, cause: Throwable? = null) : AppException(message, cause)
    class FileReadError(message: String, cause: Throwable? = null) : AppException(message, cause)
    class FileDeleteError(message: String, cause: Throwable? = null) : AppException(message, cause)
    class PlaybackError(message: String, cause: Throwable? = null) : AppException(message, cause)
    class DatabaseError(message: String, cause: Throwable? = null) : AppException(message, cause)
    class SourceUnavailable(message: String) : AppException(message)
    class Unknown(message: String, cause: Throwable? = null) : AppException(message, cause)
}

inline fun <T, R> AppResult<T>.map(transform: (T) -> R): AppResult<R> = when (this) {
    is AppResult.Success -> AppResult.Success(transform(data))
    is AppResult.Error -> this
}

inline fun <T> AppResult<T>.onSuccess(action: (T) -> Unit): AppResult<T> {
    if (this is AppResult.Success) action(data)
    return this
}

inline fun <T> AppResult<T>.onError(action: (AppException) -> Unit): AppResult<T> {
    if (this is AppResult.Error) action(exception)
    return this
}
