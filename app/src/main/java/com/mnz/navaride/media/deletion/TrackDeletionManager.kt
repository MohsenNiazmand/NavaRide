package com.mnz.navaride.media.deletion

import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.MediaStore
import androidx.activity.result.IntentSenderRequest
import com.mnz.navaride.core.result.AppException
import com.mnz.navaride.core.result.AppResult
import com.mnz.navaride.domain.model.SourceType
import com.mnz.navaride.domain.model.Track
import com.mnz.navaride.domain.repository.TrackRepository

sealed class DeleteTrackResult {
    object Deleted : DeleteTrackResult()
    data class RequiresUserConsent(val intentSenderRequest: IntentSenderRequest) : DeleteTrackResult()
    data class Error(val exception: AppException) : DeleteTrackResult()
}

class TrackDeletionManager(
    private val context: Context,
    private val trackRepository: TrackRepository
) {

    suspend fun deleteTrack(track: Track): DeleteTrackResult {
        // Disallow deleting remote or bluetooth streams
        if (track.sourceType == SourceType.BLUETOOTH || track.sourceType == SourceType.REMOTE) {
            return DeleteTrackResult.Error(
                AppException.FileDeleteError("Cannot delete remote or Bluetooth tracks")
            )
        }

        val uri = Uri.parse(track.contentUri)

        return try {
            if (uri.authority == "com.android.providers.media.documents" || uri.scheme == "content" && uri.authority != MediaStore.AUTHORITY) {
                // Storage Access Framework Document URI
                val deleted = DocumentsContract.deleteDocument(context.contentResolver, uri)
                if (deleted) {
                    trackRepository.deleteTrack(track.id)
                    DeleteTrackResult.Deleted
                } else {
                    DeleteTrackResult.Error(AppException.FileDeleteError("SAF provider refused file deletion"))
                }
            } else {
                // MediaStore URI
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    val uris = listOf(uri)
                    val pendingIntent = MediaStore.createDeleteRequest(context.contentResolver, uris)
                    val intentSenderRequest = IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                    DeleteTrackResult.RequiresUserConsent(intentSenderRequest)
                } else {
                    val rows = context.contentResolver.delete(uri, null, null)
                    if (rows > 0) {
                        trackRepository.deleteTrack(track.id)
                        DeleteTrackResult.Deleted
                    } else {
                        DeleteTrackResult.Error(AppException.FileDeleteError("MediaStore could not delete the file"))
                    }
                }
            }
        } catch (e: SecurityException) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && e is android.app.RecoverableSecurityException) {
                val request = IntentSenderRequest.Builder(e.userAction.actionIntent.intentSender).build()
                DeleteTrackResult.RequiresUserConsent(request)
            } else {
                DeleteTrackResult.Error(AppException.StoragePermissionDenied("Permission denied to delete file: ${e.message}"))
            }
        } catch (e: Exception) {
            DeleteTrackResult.Error(AppException.FileDeleteError("Error deleting file: ${e.message}", e))
        }
    }

    suspend fun onSystemConsentGranted(trackId: Long): AppResult<Unit> {
        return trackRepository.deleteTrack(trackId)
    }
}

