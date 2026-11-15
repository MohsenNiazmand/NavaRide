package com.mnz.navaride.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mnz.navaride.R
import com.mnz.navaride.media.scanner.ScanProgress

/**
 * Determines whether the full-screen initial scan loading overlay should be displayed.
 *
 * It stays visible on a fresh install/scan when the database has no tracks yet and a scan
 * is actively running. If the database already has tracks from a previous scan, or if the
 * player has already loaded a track, the overlay is skipped immediately so cold starts
 * do not show a blocking loading screen. If scanning completes with 0 tracks on the device,
 * the overlay dismisses so the user is never stuck.
 */
fun shouldShowInitialScanOverlay(
    isScanning: Boolean,
    hasTracksInDb: Boolean,
    playerHasTrack: Boolean
): Boolean {
    if (playerHasTrack) return false
    return isScanning && !hasTracksInDb
}

/**
 * Returns true if the player has a track loaded ready to display/play.
 */
fun isPlayerTrackLoaded(
    currentTrackUri: String?,
    queueSize: Int
): Boolean = !currentTrackUri.isNullOrEmpty() || queueSize > 0

/**
 * Full-screen loading state for the very first scan, so a long library load never looks like
 * a frozen app. The spinner is drawn by Compose's animation clock, independent of scan work.
 */
@Composable
fun ScanLoadingOverlay(progress: ScanProgress, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.94f))
            .clickable(enabled = false) {},
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.widthIn(max = 520.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 40.dp, vertical = 36.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(64.dp),
                    strokeWidth = 6.dp,
                    color = MaterialTheme.colorScheme.secondary,
                    trackColor = Color.White.copy(alpha = 0.08f)
                )
                Text(
                    text = stringResource(
                        if (progress.isIndexing) R.string.scan_indexing else R.string.scan_loading_title
                    ),
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center
                )
                if (progress.totalFoundCount > 0) {
                    Text(
                        text = pluralStringResource(
                            R.plurals.scan_tracks_found, progress.totalFoundCount, progress.totalFoundCount
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                Text(
                    text = stringResource(R.string.scan_loading_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
