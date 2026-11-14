package com.mnz.navaride.feature.nowplaying

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mnz.navaride.R
import com.mnz.navaride.domain.playback.PlayOrderMode
import com.mnz.navaride.domain.playback.PlaybackState
import com.mnz.navaride.domain.playback.RepeatMode
import com.mnz.navaride.ui.components.ArtworkImage
import com.mnz.navaride.ui.components.rememberArtworkAccent
import com.mnz.navaride.ui.theme.NavaElectricCyan
import com.mnz.navaride.ui.theme.NavaSurface

@Composable
fun NowPlayingScreen(
    playbackState: PlaybackState,
    positionFlow: kotlinx.coroutines.flow.Flow<Long>,
    onPlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onPlayOrderClick: () -> Unit,
    isFavorite: Boolean = false,
    onFavoriteToggle: (() -> Unit)? = null,
    onDeleteClick: (() -> Unit)? = null,
    accentOverride: Color? = null,
    modifier: Modifier = Modifier
) {
    val artColor by rememberArtworkAccent(playbackState.currentTrackUri)
    val animatedAccent by animateColorAsState(artColor ?: NavaElectricCyan, tween(600), label = "accent")
    val accent = accentOverride ?: animatedAccent
    // Darker, richer base: deepen the theme background and tint it with a darkened accent
    val background = lerp(MaterialTheme.colorScheme.background, Color.Black, 0.55f)
    val glow = lerp(accent, Color.Black, 0.45f)
    val onBackground = MaterialTheme.colorScheme.onBackground

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(background)
            .background(
                Brush.verticalGradient(
                    colors = listOf(glow.copy(alpha = 0.50f), glow.copy(alpha = 0.14f), Color.Transparent)
                )
            )
    ) {
        // Ambient Blurred Backdrop behind visualizer
        if (!playbackState.currentTrackUri.isNullOrEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = 1.35f
                        scaleY = 1.35f
                        alpha = 0.18f
                    }
                    .blur(60.dp)
            ) {
                ArtworkImage(
                    contentUri = playbackState.currentTrackUri,
                    sizePx = 256,
                    modifier = Modifier.fillMaxSize()
                ) {
                    // Empty fallback when no artwork
                }
            }
            // Dark radial vignette overlay for rich depth without hurting legibility
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.45f),
                                Color.Black.copy(alpha = 0.85f)
                            )
                        )
                    )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(start = 32.dp, end = 32.dp, top = 16.dp, bottom = 16.dp)
        ) {
            // Cover area: the visualizer rises behind a glassy cover (bars never touch the title)
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                VisualizerBackground(
                    isPlaying = playbackState.isPlaying,
                    accent = accent,
                    modifier = Modifier.fillMaxSize()
                )
                BoxWithConstraints(
                    modifier = Modifier.fillMaxSize().padding(vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val side = minOf(maxHeight, maxWidth * 0.6f)
                    // Soft glow behind the cover (a shadow would show through the translucent cover)
                    Box(
                        modifier = Modifier
                            .size(side * 1.25f)
                            .background(
                                Brush.radialGradient(listOf(accent.copy(alpha = 0.32f), Color.Transparent))
                            )
                    )
                    ArtworkImage(
                        contentUri = playbackState.currentTrackUri,
                        sizePx = 640,
                        modifier = Modifier
                            .size(side)
                            .clip(RoundedCornerShape(28.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(accent.copy(alpha = 0.28f), NavaSurface.copy(alpha = 0.6f))
                                )
                            )
                            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(28.dp))
                            // Glass fade: the lower half becomes translucent so the bars behind it show
                            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                            .drawWithContent {
                                drawContent()
                                drawRect(
                                    brush = Brush.verticalGradient(
                                        0f to Color.Black,
                                        0.45f to Color.Black,
                                        1f to Color.Black.copy(alpha = 0.18f)
                                    ),
                                    blendMode = BlendMode.DstIn
                                )
                            }
                    ) {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(96.dp)
                        )
                    }
                }
            }

            // Title block on its own clean strip with a soft dark scrim for readability
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.35f)))
                    )
                    .padding(top = 12.dp, bottom = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = playbackState.title.ifEmpty { stringResource(R.string.label_unknown_title) },
                    style = MaterialTheme.typography.headlineLarge.copy(fontSize = 32.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = onBackground
                )
                Text(
                    text = playbackState.artist.ifEmpty { stringResource(R.string.label_unknown_artist) },
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Bottom dock: seek bar with the controls directly beneath it, across the full width
            ProgressSection(playbackState, positionFlow, accent, onSeekTo)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.Start),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PlayOrderButton(
                        mode = PlayOrderMode.from(playbackState.shuffleMode, playbackState.repeatMode),
                        accent = accent,
                        onClick = onPlayOrderClick
                    )
                    if (onFavoriteToggle != null) {
                        IconButton(onClick = onFavoriteToggle, modifier = Modifier.size(64.dp)) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                contentDescription = stringResource(
                                    if (isFavorite) R.string.action_unfavorite else R.string.action_favorite
                                ),
                                tint = if (isFavorite) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(36.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledIconButton(
                        onClick = onSkipPrevious,
                        enabled = playbackState.hasPrevious || playbackState.repeatMode == RepeatMode.ALL,
                        modifier = Modifier.size(80.dp),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = onBackground.copy(alpha = 0.10f),
                            contentColor = onBackground
                        )
                    ) {
                        Icon(
                            Icons.Default.SkipPrevious,
                            contentDescription = stringResource(R.string.action_previous),
                            modifier = Modifier.size(42.dp)
                        )
                    }
                    FilledIconButton(
                        onClick = onPlayPause,
                        modifier = Modifier.size(104.dp),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = accent,
                            contentColor = Color.White
                        )
                    ) {
                        Crossfade(targetState = playbackState.isPlaying, animationSpec = tween(180), label = "playPause") { playing ->
                            Icon(
                                imageVector = if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = stringResource(if (playing) R.string.action_pause else R.string.action_play),
                                modifier = Modifier.size(58.dp)
                            )
                        }
                    }
                    FilledIconButton(
                        onClick = onSkipNext,
                        enabled = playbackState.hasNext || playbackState.repeatMode == RepeatMode.ALL,
                        modifier = Modifier.size(80.dp),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = onBackground.copy(alpha = 0.10f),
                            contentColor = onBackground
                        )
                    ) {
                        Icon(
                            Icons.Default.SkipNext,
                            contentDescription = stringResource(R.string.action_next),
                            modifier = Modifier.size(42.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onDeleteClick != null) {
                        IconButton(
                            onClick = onDeleteClick,
                            modifier = Modifier
                                .size(60.dp)
                                .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = stringResource(R.string.action_delete_file),
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun ProgressSection(
    state: PlaybackState,
    positionFlow: kotlinx.coroutines.flow.Flow<Long>,
    accent: Color,
    onSeekTo: (Long) -> Unit
) {
    val positionMs by positionFlow.collectAsState(initial = 0L)
    val duration = state.durationMs.coerceAtLeast(0L)
    val position = positionMs.coerceIn(0L, duration.coerceAtLeast(1L))
    val fraction = if (duration > 0) position.toFloat() / duration.toFloat() else 0f
    val onBackground = MaterialTheme.colorScheme.onBackground

    Column {
        Slider(
            value = fraction,
            onValueChange = { onSeekTo((it * duration).toLong()) },
            modifier = Modifier.fillMaxWidth().height(40.dp),
            thumb = {
                Box(
                    Modifier
                        .size(26.dp)
                        .shadow(4.dp, CircleShape)
                        .background(Color.White, CircleShape)
                        .border(5.dp, accent, CircleShape)
                )
            },
            track = { sliderState ->
                SliderDefaults.Track(
                    sliderState = sliderState,
                    modifier = Modifier.height(10.dp),
                    colors = SliderDefaults.colors(
                        activeTrackColor = accent,
                        inactiveTrackColor = onBackground.copy(alpha = 0.22f)
                    ),
                    thumbTrackGapSize = 0.dp,
                    drawStopIndicator = null
                )
            }
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                formatTime(position),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                formatTime(duration),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PlayOrderButton(mode: PlayOrderMode, accent: Color, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(60.dp)) {
        AnimatedContent(
            targetState = mode,
            transitionSpec = {
                (fadeIn(tween(200)) + scaleIn(tween(200), initialScale = 0.6f)) togetherWith
                    (fadeOut(tween(120)) + scaleOut(tween(120), targetScale = 0.6f))
            },
            label = "playOrder"
        ) { m ->
            Icon(
                imageVector = when (m) {
                    PlayOrderMode.NORMAL -> Icons.AutoMirrored.Filled.PlaylistPlay
                    PlayOrderMode.SHUFFLE -> Icons.Default.Shuffle
                    PlayOrderMode.REPEAT_ONE -> Icons.Default.RepeatOne
                },
                contentDescription = stringResource(
                    when (m) {
                        PlayOrderMode.NORMAL -> R.string.play_order_normal
                        PlayOrderMode.SHUFFLE -> R.string.play_order_shuffle
                        PlayOrderMode.REPEAT_ONE -> R.string.play_order_repeat_one
                    }
                ),
                tint = if (m == PlayOrderMode.NORMAL) MaterialTheme.colorScheme.onSurfaceVariant else accent,
                modifier = Modifier.size(34.dp)
            )
        }
    }
}

private fun formatTime(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    return String.format("%02d:%02d", totalSeconds / 60, totalSeconds % 60)
}
