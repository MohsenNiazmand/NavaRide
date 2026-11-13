package com.mnz.navaride.feature.nowplaying

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import com.mnz.navaride.domain.playback.PlayOrderMode
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mnz.navaride.R
import com.mnz.navaride.ui.components.ArtworkImage
import com.mnz.navaride.domain.playback.PlaybackState
import com.mnz.navaride.domain.playback.RepeatMode
import com.mnz.navaride.ui.theme.NavaBlue
import com.mnz.navaride.ui.theme.NavaCyan
import com.mnz.navaride.ui.theme.NavaNavy
import com.mnz.navaride.ui.theme.NavaSurface

@Composable
fun NowPlayingScreen(
    playbackState: PlaybackState,
    onPlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onPlayOrderClick: () -> Unit,
    onFavoriteToggle: (() -> Unit)? = null,
    onDeleteClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
    VisualizerBackground(
        isPlaying = playbackState.isPlaying,
        modifier = Modifier.fillMaxSize()
    )
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left Column: Album Art Card (Touch friendly & High Contrast)
        Box(
            modifier = Modifier
                .weight(0.42f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(16.dp))
                .background(NavaNavy),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(220.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(NavaSurface),
                    contentAlignment = Alignment.Center
                ) {
                    ArtworkImage(
                        contentUri = playbackState.currentTrackUri,
                        sizePx = 512,
                        modifier = Modifier.size(220.dp)
                    ) {
                    if (playbackState.title.isEmpty()) {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = NavaCyan,
                            modifier = Modifier.size(64.dp)
                        )
                    } else {
                        Text(
                            text = playbackState.title.take(1).uppercase(),
                            style = MaterialTheme.typography.displayLarge,
                            color = NavaCyan
                        )
                    }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (playbackState.album.isNotEmpty()) {
                    Text(
                        text = playbackState.album,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
            }
        }

        // Right Column: Info, Slider, and Large Controls
        Column(
            modifier = Modifier
                .weight(0.58f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Track Info Header
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = playbackState.title.ifEmpty { stringResource(R.string.label_unknown_title) },
                            style = MaterialTheme.typography.headlineLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = playbackState.artist.ifEmpty { stringResource(R.string.label_unknown_artist) },
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Optional Delete File Button (Safe & Destructive colored)
                    if (onDeleteClick != null) {
                        IconButton(
                            onClick = onDeleteClick,
                            modifier = Modifier.size(52.dp)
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

            // Progress Slider
            Column {
                val duration = playbackState.durationMs.coerceAtLeast(0L)
                val position = playbackState.currentPositionMs.coerceIn(0L, duration.coerceAtLeast(1L))
                val sliderValue = if (duration > 0) position.toFloat() / duration.toFloat() else 0f

                Slider(
                    value = sliderValue,
                    onValueChange = { fraction ->
                        onSeekTo((fraction * duration).toLong())
                    },
                    colors = SliderDefaults.colors(
                        thumbColor = NavaCyan,
                        activeTrackColor = NavaBlue,
                        inactiveTrackColor = NavaSurface
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = formatTime(position),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = formatTime(duration),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Big Car Transport Controls (56dp-72dp targets for driving safety)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Play order: normal -> shuffle -> repeat one
                val orderMode = PlayOrderMode.from(playbackState.shuffleMode, playbackState.repeatMode)
                IconButton(
                    onClick = onPlayOrderClick,
                    modifier = Modifier.size(56.dp)
                ) {
                    AnimatedContent(
                        targetState = orderMode,
                        transitionSpec = {
                            (fadeIn(tween(200)) + scaleIn(tween(200), initialScale = 0.6f)) togetherWith
                                (fadeOut(tween(120)) + scaleOut(tween(120), targetScale = 0.6f))
                        },
                        label = "playOrder"
                    ) { mode ->
                        Icon(
                            imageVector = when (mode) {
                                PlayOrderMode.NORMAL -> Icons.AutoMirrored.Filled.PlaylistPlay
                                PlayOrderMode.SHUFFLE -> Icons.Default.Shuffle
                                PlayOrderMode.REPEAT_ONE -> Icons.Default.RepeatOne
                            },
                            contentDescription = stringResource(
                                when (mode) {
                                    PlayOrderMode.NORMAL -> R.string.play_order_normal
                                    PlayOrderMode.SHUFFLE -> R.string.play_order_shuffle
                                    PlayOrderMode.REPEAT_ONE -> R.string.play_order_repeat_one
                                }
                            ),
                            tint = if (mode == PlayOrderMode.NORMAL) MaterialTheme.colorScheme.onSurfaceVariant else NavaCyan,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                // Previous (Large 60dp)
                FilledIconButton(
                    onClick = onSkipPrevious,
                    enabled = playbackState.hasPrevious || playbackState.repeatMode == RepeatMode.ALL,
                    modifier = Modifier.size(60.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = NavaNavy)
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipPrevious,
                        contentDescription = stringResource(R.string.action_previous),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                // Play / Pause (Extra Large 72dp for effortless driving tap)
                FilledIconButton(
                    onClick = onPlayPause,
                    modifier = Modifier.size(72.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = NavaBlue)
                ) {
                    Icon(
                        imageVector = if (playbackState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = stringResource(if (playbackState.isPlaying) R.string.action_pause else R.string.action_play),
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }

                // Next (Large 60dp)
                FilledIconButton(
                    onClick = onSkipNext,
                    enabled = playbackState.hasNext || playbackState.repeatMode == RepeatMode.ALL,
                    modifier = Modifier.size(60.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = NavaNavy)
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = stringResource(R.string.action_next),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
    }
}

private fun formatTime(millis: Long): String {
    val totalSeconds = (millis / 1000).coerceAtLeast(0)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format("%02d:%02d", minutes, seconds)
}

