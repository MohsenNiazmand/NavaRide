package com.mnz.navaride.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mnz.navaride.R
import com.mnz.navaride.core.perf.LocalPerformanceProfile
import com.mnz.navaride.domain.model.Track
import com.mnz.navaride.media.artwork.ArtworkLoader
import com.mnz.navaride.ui.theme.NavaNavy
import com.mnz.navaride.ui.theme.NavaSurface

@Composable
fun TrackListItem(
    track: Track,
    onClick: () -> Unit,
    onFavoriteToggle: () -> Unit,
    onDeleteClick: (() -> Unit)? = null,
    isCurrent: Boolean = false,
    isPlaying: Boolean = false,
    loadArtwork: Boolean = true,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (isCurrent) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                else androidx.compose.ui.graphics.Color.Transparent
            )
            .clickable(onClick = onClick)
            .padding(end = 12.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .padding(end = 8.dp)
                .width(4.dp)
                .height(56.dp)
                .background(
                    if (isCurrent) MaterialTheme.colorScheme.primary
                    else androidx.compose.ui.graphics.Color.Transparent
                )
        )
        // Thumbnail: artwork with a letter / state fallback
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(NavaSurface),
            contentAlignment = Alignment.Center
        ) {
            val isLite = LocalPerformanceProfile.current.isLite
            val artKey = track.albumArtCacheKey ?: ArtworkLoader.buildAlbumCacheKey(
                artist = track.artist,
                albumArtist = track.albumArtist,
                album = track.album,
                fallbackUri = track.contentUri
            )
            ArtworkImage(
                contentUri = track.contentUri,
                cacheKey = artKey,
                sizePx = if (isLite) 96 else 128,
                loadEnabled = loadArtwork,
                deferMs = if (isLite) 60L else 0L,
                preferRgb565 = isLite,
                modifier = Modifier.size(64.dp)
            ) {
                ArtworkPlaceholder(
                    shape = RoundedCornerShape(10.dp),
                    monogram = track.title.take(1).uppercase()
                )
            }
            if (isCurrent) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.GraphicEq else Icons.Default.Pause,
                        contentDescription = stringResource(
                            if (isPlaying) R.string.state_now_playing else R.string.state_paused
                        ),
                        tint = androidx.compose.ui.graphics.Color.White
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Title and Artist
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = track.title.ifEmpty { track.displayName },
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp),
                fontWeight = if (isCurrent) androidx.compose.ui.text.font.FontWeight.Bold else null,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = track.artist.ifEmpty { stringResource(R.string.label_unknown_artist) },
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Favorite Toggle Button
        IconButton(
            onClick = onFavoriteToggle,
            modifier = Modifier.size(56.dp)
        ) {
            Icon(
                modifier = Modifier.size(30.dp),
                imageVector = if (track.isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                contentDescription = stringResource(
                    if (track.isFavorite) R.string.action_unfavorite else R.string.action_favorite
                ),
                tint = if (track.isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Delete File Button, separated from Favorite to avoid accidental taps
        if (onDeleteClick != null) {
            Spacer(modifier = Modifier.width(16.dp))
            IconButton(
                onClick = onDeleteClick,
                modifier = Modifier.size(64.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = stringResource(R.string.action_delete_file),
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

