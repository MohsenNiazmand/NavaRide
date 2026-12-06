package com.mnz.navaride.feature.nowplaying

import android.content.Context
import android.media.AudioManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.os.Build
import com.mnz.navaride.R
import com.mnz.navaride.core.perf.LocalPerformanceProfile
import com.mnz.navaride.domain.playback.PlayOrderMode
import com.mnz.navaride.domain.playback.PlaybackState
import com.mnz.navaride.domain.playback.RepeatMode
import com.mnz.navaride.ui.components.ArtworkImage
import com.mnz.navaride.ui.components.rememberArtworkAccent
import com.mnz.navaride.ui.theme.NavaElectricCyan
import com.mnz.navaride.ui.theme.NavaSurface
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private sealed class GestureHudState {
    data class TrackSkip(val action: HorizontalSwipeAction) : GestureHudState()
    data class FolderSkip(val action: HorizontalSwipeAction) : GestureHudState()
    data class PlayPauseToggle(val isNowPlaying: Boolean) : GestureHudState()
    data class SeekScrub(val targetMs: Long, val durationMs: Long, val deltaMs: Long) : GestureHudState()
    data class Volume(val current: Int, val max: Int) : GestureHudState()
}

private enum class CoverTransition {
    NEXT_HORIZONTAL,
    PREVIOUS_HORIZONTAL,
    NEXT_VERTICAL,
    PREVIOUS_VERTICAL
}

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
    currentFolderName: String? = null,
    onNextFolder: (() -> Unit)? = null,
    onPreviousFolder: (() -> Unit)? = null,
    swipeTrackEnabled: Boolean = true,
    twoFingerVolumeEnabled: Boolean = true,
    twoFingerSeekEnabled: Boolean = true,
    folderSwipeEnabled: Boolean = true,
    doubleTapPlayPauseEnabled: Boolean = true,
    showGestureGuide: Boolean = false,
    onDismissGestureGuide: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }

    val latestOnPlayPause by rememberUpdatedState(onPlayPause)
    val latestOnSeekTo by rememberUpdatedState(onSeekTo)
    val latestDurationMs by rememberUpdatedState(playbackState.durationMs)
    val latestIsPlaying by rememberUpdatedState(playbackState.isPlaying)
    val latestOnSkipNext by rememberUpdatedState(onSkipNext)
    val latestOnSkipPrevious by rememberUpdatedState(onSkipPrevious)
    val latestOnNextFolder by rememberUpdatedState(onNextFolder)
    val latestOnPreviousFolder by rememberUpdatedState(onPreviousFolder)
    val latestSwipeTrackEnabled by rememberUpdatedState(swipeTrackEnabled)
    val latestTwoFingerVolumeEnabled by rememberUpdatedState(twoFingerVolumeEnabled)
    val latestTwoFingerSeekEnabled by rememberUpdatedState(twoFingerSeekEnabled)
    val latestFolderSwipeEnabled by rememberUpdatedState(folderSwipeEnabled)
    val latestDoubleTapEnabled by rememberUpdatedState(doubleTapPlayPauseEnabled)

    // Non-state ref for current playback position so 2-finger seek reads fresh position
    // without causing NowPlayingScreen to recompose on every 500ms tick.
    val latestPositionMsRef = remember { LongArray(1) }
    LaunchedEffect(positionFlow) {
        positionFlow.collect { latestPositionMsRef[0] = it }
    }
    var gestureScrubPositionMs by remember { mutableStateOf<Long?>(null) }

    var hudState by remember { mutableStateOf<GestureHudState?>(null) }
    var hudTriggerNonce by remember { mutableIntStateOf(0) }
    var coverTransition by remember { mutableStateOf(CoverTransition.NEXT_HORIZONTAL) }

    // Auto-hide gesture HUD after brief feedback window
    LaunchedEffect(hudTriggerNonce) {
        if (hudState != null) {
            val timeoutMs = when (hudState) {
                is GestureHudState.Volume,
                is GestureHudState.FolderSkip -> 1250L
                else -> 750L
            }
            delay(timeoutMs)
            hudState = null
        }
    }

    val perf = LocalPerformanceProfile.current

    // Skip redundant Palette extraction when parent already supplies unifiedAccent
    val artColor by rememberArtworkAccent(if (accentOverride == null) playbackState.currentTrackUri else null)
    val accent = when {
        accentOverride != null -> accentOverride
        !perf.animateAccent -> artColor ?: NavaElectricCyan
        else -> animateColorAsState(artColor ?: NavaElectricCyan, tween(300), label = "accent").value
    }
    // Darker, richer base: deepen the theme background and tint it with a darkened accent
    val background = lerp(MaterialTheme.colorScheme.background, Color.Black, 0.55f)
    val glow = lerp(accent, Color.Black, 0.45f)
    val onBackground = MaterialTheme.colorScheme.onBackground

    val swipeThresholdPx = with(density) { 72.dp.toPx() }
    val twoFingerLockPx = with(density) { 18.dp.toPx() }
    val tapSlopPx = with(density) { 18.dp.toPx() }
    val doubleTapDistancePx = with(density) { 56.dp.toPx() }
    val volumeStepPx = with(density) { 26.dp.toPx() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val topGlow = Brush.verticalGradient(
                    colors = listOf(glow.copy(alpha = 0.50f), glow.copy(alpha = 0.14f), Color.Transparent)
                )
                onDrawBehind {
                    drawRect(background)
                    drawRect(topGlow)
                }
            }
    ) {
        // Ambient Backdrop behind visualizer:
        // In Lite (or API < 31 where Modifier.blur is a no-op), upscale a tiny 64px bitmap
        // with bilinear filtering for a free soft-blur effect without GPU blur passes.
        if (!playbackState.currentTrackUri.isNullOrEmpty()) {
            val useGpuBlur = perf.enableBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        if (useGpuBlur) {
                            scaleX = 1.25f
                            scaleY = 1.25f
                        }
                        alpha = 0.18f
                    }
                    .then(if (useGpuBlur) Modifier.blur(24.dp) else Modifier)
            ) {
                ArtworkImage(
                    contentUri = playbackState.currentTrackUri,
                    sizePx = if (useGpuBlur) 128 else 64,
                    modifier = Modifier.fillMaxSize()
                ) {}
            }
            // Dark vignette overlay (cached Brush in Full, cheap flat scrim in Lite)
            if (perf.isLite) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.35f))
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithCache {
                            val vignette = Brush.radialGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.45f),
                                    Color.Black.copy(alpha = 0.85f)
                                )
                            )
                            onDrawBehind { drawRect(vignette) }
                        }
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(start = 28.dp, end = 28.dp, top = 12.dp, bottom = 10.dp)
        ) {
            // Dedicated Upper Gesture Zone (everything above the Seek Bar):
            // - 1-finger horizontal swipe -> Next / Previous track
            // - 2-finger vertical drag -> Media volume up / down
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .pointerInput(showGestureGuide) {
                        if (showGestureGuide) return@pointerInput
                        var lastTapTimeMs = 0L
                        var lastTapX = 0f
                        var lastTapY = 0f
                        var lastDoubleTapHandledMs = 0L

                        awaitEachGesture {
                            val firstDown = awaitFirstDown(requireUnconsumed = false)
                            val downPos = firstDown.position
                            var prevSinglePos = downPos
                            var totalDx = 0f
                            var totalDy = 0f
                            var sawMultiTouch = false
                            var prevTwoFingerX: Float? = null
                            var prevTwoFingerY: Float? = null
                            var twoFingerAxis = TwoFingerAxis.UNDECIDED
                            var twoFingerTotalDx = 0f
                            var twoFingerTotalDy = 0f
                            var scrubStartPosMs = 0L
                            var scrubTargetMs: Long? = null
                            var accumulatedVolDy = 0f

                            while (true) {
                                val event = awaitPointerEvent()
                                val pressed = event.changes.filter { it.pressed }
                                if (pressed.isEmpty()) {
                                    if (sawMultiTouch && twoFingerAxis == TwoFingerAxis.HORIZONTAL_SEEK) {
                                        val finalTarget = scrubTargetMs
                                        gestureScrubPositionMs = null
                                        if (finalTarget != null) {
                                            latestOnSeekTo(finalTarget)
                                        }
                                        lastTapTimeMs = 0L
                                    } else if (!sawMultiTouch) {
                                        val isTap = kotlin.math.abs(totalDx) < tapSlopPx &&
                                            kotlin.math.abs(totalDy) < tapSlopPx
                                        if (isTap && latestDoubleTapEnabled) {
                                            val nowMs = android.os.SystemClock.uptimeMillis()
                                            if (nowMs - lastDoubleTapHandledMs < 350L) {
                                                lastTapTimeMs = 0L
                                            } else if (isDoubleTap(
                                                    lastTapTimeMs = lastTapTimeMs,
                                                    nowMs = nowMs,
                                                    lastTapX = lastTapX,
                                                    lastTapY = lastTapY,
                                                    nowX = prevSinglePos.x,
                                                    nowY = prevSinglePos.y,
                                                    maxDistancePx = doubleTapDistancePx
                                                )
                                            ) {
                                                lastTapTimeMs = 0L
                                                lastDoubleTapHandledMs = nowMs
                                                val willBePlaying = !latestIsPlaying
                                                latestOnPlayPause()
                                                hudState = GestureHudState.PlayPauseToggle(willBePlaying)
                                                hudTriggerNonce++
                                            } else {
                                                lastTapTimeMs = nowMs
                                                lastTapX = prevSinglePos.x
                                                lastTapY = prevSinglePos.y
                                            }
                                        } else {
                                            lastTapTimeMs = 0L
                                            val action = classifySingleFingerSwipe(
                                                totalDx = totalDx,
                                                totalDy = totalDy,
                                                thresholdPx = swipeThresholdPx,
                                                sawMultiTouch = false,
                                                trackSwipeEnabled = latestSwipeTrackEnabled,
                                                folderSwipeEnabled = latestFolderSwipeEnabled && latestOnNextFolder != null
                                            )
                                            when (action) {
                                                SingleFingerSwipeAction.NEXT_TRACK -> {
                                                    coverTransition = CoverTransition.NEXT_HORIZONTAL
                                                    latestOnSkipNext()
                                                    hudState = GestureHudState.TrackSkip(HorizontalSwipeAction.NEXT)
                                                    hudTriggerNonce++
                                                }
                                                SingleFingerSwipeAction.PREVIOUS_TRACK -> {
                                                    coverTransition = CoverTransition.PREVIOUS_HORIZONTAL
                                                    latestOnSkipPrevious()
                                                    hudState = GestureHudState.TrackSkip(HorizontalSwipeAction.PREVIOUS)
                                                    hudTriggerNonce++
                                                }
                                                SingleFingerSwipeAction.NEXT_FOLDER -> {
                                                    coverTransition = CoverTransition.NEXT_VERTICAL
                                                    latestOnNextFolder?.invoke()
                                                    hudState = GestureHudState.FolderSkip(HorizontalSwipeAction.NEXT)
                                                    hudTriggerNonce++
                                                }
                                                SingleFingerSwipeAction.PREVIOUS_FOLDER -> {
                                                    coverTransition = CoverTransition.PREVIOUS_VERTICAL
                                                    latestOnPreviousFolder?.invoke()
                                                    hudState = GestureHudState.FolderSkip(HorizontalSwipeAction.PREVIOUS)
                                                    hudTriggerNonce++
                                                }
                                                SingleFingerSwipeAction.NONE -> Unit
                                            }
                                        }
                                    } else {
                                        lastTapTimeMs = 0L
                                    }
                                    break
                                }

                                if (pressed.size >= 2) {
                                    if (!sawMultiTouch) {
                                        sawMultiTouch = true
                                        scrubStartPosMs = latestPositionMsRef[0].coerceAtLeast(0L)
                                    }
                                    val centroidX = (pressed[0].position.x + pressed[1].position.x) * 0.5f
                                    val centroidY = (pressed[0].position.y + pressed[1].position.y) * 0.5f
                                    val prevX = prevTwoFingerX
                                    val prevY = prevTwoFingerY
                                    if (prevX != null && prevY != null) {
                                        val dx = centroidX - prevX
                                        val dy = centroidY - prevY
                                        twoFingerTotalDx += dx
                                        twoFingerTotalDy += dy
                                        twoFingerAxis = resolveTwoFingerAxis(
                                            currentAxis = twoFingerAxis,
                                            totalDx = twoFingerTotalDx,
                                            totalDy = twoFingerTotalDy,
                                            lockThresholdPx = twoFingerLockPx,
                                            volumeEnabled = latestTwoFingerVolumeEnabled,
                                            seekEnabled = latestTwoFingerSeekEnabled && latestDurationMs > 0L
                                        )
                                        if (twoFingerAxis == TwoFingerAxis.VERTICAL_VOLUME && latestTwoFingerVolumeEnabled) {
                                            accumulatedVolDy += dy
                                            val stepResult = computeVolumeSteps(accumulatedVolDy, volumeStepPx)
                                            if (stepResult.deltaSteps != 0) {
                                                accumulatedVolDy = stepResult.remainingDy
                                                audioManager?.let { am ->
                                                    val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                                                    val curVol = am.getStreamVolume(AudioManager.STREAM_MUSIC)
                                                    val newVol = applyVolumeDelta(curVol, stepResult.deltaSteps, maxVol)
                                                    if (newVol != curVol) {
                                                        try {
                                                            am.setStreamVolume(AudioManager.STREAM_MUSIC, newVol, 0)
                                                        } catch (_: Throwable) {}
                                                    }
                                                    hudState = GestureHudState.Volume(current = newVol, max = maxVol)
                                                    hudTriggerNonce++
                                                }
                                            }
                                        } else if (twoFingerAxis == TwoFingerAxis.HORIZONTAL_SEEK && latestTwoFingerSeekEnabled && latestDurationMs > 0L) {
                                            val target = computeScrubTargetMs(
                                                startPositionMs = scrubStartPosMs,
                                                totalDx = twoFingerTotalDx,
                                                gestureWidthPx = size.width.toFloat(),
                                                durationMs = latestDurationMs
                                            )
                                            scrubTargetMs = target
                                            gestureScrubPositionMs = target
                                            hudState = GestureHudState.SeekScrub(
                                                targetMs = target,
                                                durationMs = latestDurationMs,
                                                deltaMs = target - scrubStartPosMs
                                            )
                                            hudTriggerNonce++
                                        }
                                    }
                                    prevTwoFingerX = centroidX
                                    prevTwoFingerY = centroidY
                                    pressed.forEach { it.consume() }
                                } else {
                                    prevTwoFingerX = null
                                    prevTwoFingerY = null
                                    if (!sawMultiTouch) {
                                        val curPos = pressed[0].position
                                        totalDx += (curPos.x - prevSinglePos.x)
                                        totalDy += (curPos.y - prevSinglePos.y)
                                        prevSinglePos = curPos
                                    }
                                }
                            }
                        }
                    }
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Cover area: in Full mode visualizer rises behind a glassy DstIn cover;
                    // in Lite mode visualizer renders softly on top of the cover (zero Offscreen cost).
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        if (perf.enableVisualizer && !perf.isLite) {
                            VisualizerBackground(
                                isPlaying = playbackState.isPlaying,
                                accent = accent,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        BoxWithConstraints(
                            modifier = Modifier.fillMaxSize().padding(vertical = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val side = minOf(maxHeight, maxWidth * 0.62f)
                            if (!perf.isLite) {
                                Box(
                                    modifier = Modifier
                                        .size(side * 1.25f)
                                        .drawWithCache {
                                            val glowBrush = Brush.radialGradient(
                                                listOf(accent.copy(alpha = 0.32f), Color.Transparent)
                                            )
                                            onDrawBehind { drawRect(glowBrush) }
                                        }
                                )
                            }
                            val coverShape = RoundedCornerShape(if (perf.isLite) 16.dp else 26.dp)
                            val coverContent: @Composable (String?) -> Unit = { trackUri ->
                                val coverModifier = if (perf.isLite) {
                                    Modifier
                                        .size(side)
                                        .clip(coverShape)
                                        .background(NavaSurface)
                                        .drawWithCache {
                                            val bottomScrim = Brush.verticalGradient(
                                                0.55f to Color.Transparent,
                                                1f to Color.Black.copy(alpha = 0.42f)
                                            )
                                            onDrawWithContent {
                                                drawContent()
                                                drawRect(bottomScrim)
                                            }
                                        }
                                } else {
                                    Modifier
                                        .size(side)
                                        .clip(coverShape)
                                        .background(
                                            Brush.linearGradient(
                                                listOf(accent.copy(alpha = 0.28f), NavaSurface.copy(alpha = 0.6f))
                                            )
                                        )
                                        .border(1.dp, Color.White.copy(alpha = 0.18f), coverShape)
                                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                                        .drawWithCache {
                                            val fadeMask = Brush.verticalGradient(
                                                0f to Color.Black,
                                                0.45f to Color.Black,
                                                1f to Color.Black.copy(alpha = 0.18f)
                                            )
                                            onDrawWithContent {
                                                drawContent()
                                                drawRect(brush = fadeMask, blendMode = BlendMode.DstIn)
                                            }
                                        }
                                }
                                ArtworkImage(
                                    contentUri = trackUri,
                                    sizePx = perf.artworkMaxPx,
                                    modifier = coverModifier
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MusicNote,
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.85f),
                                        modifier = Modifier.size(92.dp)
                                    )
                                }
                            }
                            // Lightweight cover transition: simple fade in Lite, carousel slide in Full
                            AnimatedContent(
                                targetState = playbackState.currentTrackUri,
                                transitionSpec = {
                                    if (!perf.enableTransitions) {
                                        fadeIn(tween(120)) togetherWith fadeOut(tween(90))
                                    } else {
                                        val enterSpec = tween<androidx.compose.ui.unit.IntOffset>(260, easing = FastOutSlowInEasing)
                                        val exitSpec = tween<androidx.compose.ui.unit.IntOffset>(220, easing = FastOutSlowInEasing)
                                        val enterScale = scaleIn(
                                            animationSpec = tween(260, easing = FastOutSlowInEasing),
                                            initialScale = 0.78f
                                        ) + fadeIn(tween(200))
                                        val exitScale = scaleOut(
                                            animationSpec = tween(220, easing = FastOutSlowInEasing),
                                            targetScale = 0.78f
                                        ) + fadeOut(tween(160))

                                        val transform = when (coverTransition) {
                                            CoverTransition.NEXT_HORIZONTAL ->
                                                (slideInHorizontally(enterSpec) { (it * 0.55f).toInt() } + enterScale) togetherWith
                                                    (slideOutHorizontally(exitSpec) { (-it * 0.55f).toInt() } + exitScale)
                                            CoverTransition.PREVIOUS_HORIZONTAL ->
                                                (slideInHorizontally(enterSpec) { (-it * 0.55f).toInt() } + enterScale) togetherWith
                                                    (slideOutHorizontally(exitSpec) { (it * 0.55f).toInt() } + exitScale)
                                            CoverTransition.NEXT_VERTICAL ->
                                                // Swipe bottom -> top: new cover rises from bottom (+Y), old exits to top (-Y)
                                                (slideInVertically(enterSpec) { (it * 0.55f).toInt() } + enterScale) togetherWith
                                                    (slideOutVertically(exitSpec) { (-it * 0.55f).toInt() } + exitScale)
                                            CoverTransition.PREVIOUS_VERTICAL ->
                                                // Swipe top -> bottom: new cover drops from top (-Y), old exits to bottom (+Y)
                                                (slideInVertically(enterSpec) { (-it * 0.55f).toInt() } + enterScale) togetherWith
                                                    (slideOutVertically(exitSpec) { (it * 0.55f).toInt() } + exitScale)
                                        }
                                        transform.using(SizeTransform(clip = false))
                                    }
                                },
                                label = "coverSlide"
                            ) { trackUri ->
                                coverContent(trackUri)
                            }
                        }
                        if (perf.enableVisualizer && perf.isLite) {
                            VisualizerBackground(
                                isPlaying = playbackState.isPlaying,
                                accent = accent,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    // Title block on its own clean strip
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (perf.isLite) {
                                    Modifier.background(Color.Black.copy(alpha = 0.25f))
                                } else {
                                    Modifier.drawWithCache {
                                        val stripGrad = Brush.verticalGradient(
                                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.35f))
                                        )
                                        onDrawBehind { drawRect(stripGrad) }
                                    }
                                }
                            )
                            .padding(top = 8.dp, bottom = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = playbackState.title.ifEmpty { stringResource(R.string.label_unknown_title) },
                            style = MaterialTheme.typography.headlineLarge.copy(fontSize = 30.sp, fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = onBackground
                        )
                        Text(
                            text = playbackState.artist.ifEmpty { stringResource(R.string.label_unknown_artist) },
                            style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Live Gesture Feedback HUD (Volume bar, Folder preview, or Track Skip indicator)
                androidx.compose.animation.AnimatedVisibility(
                    visible = hudState != null && !showGestureGuide,
                    enter = fadeIn(tween(120)) + scaleIn(tween(120), initialScale = 0.92f),
                    exit = fadeOut(tween(220)),
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    hudState?.let { hud ->
                        GestureFeedbackHud(
                            hud = hud,
                            accent = accent,
                            currentFolderName = currentFolderName
                        )
                    }
                }

                // First-launch Animated Gesture Walkthrough anchored strictly over the active gesture zone
                androidx.compose.animation.AnimatedVisibility(
                    visible = showGestureGuide,
                    enter = fadeIn(tween(250)),
                    exit = fadeOut(tween(200)),
                    modifier = Modifier.fillMaxSize()
                ) {
                    HomeGestureWalkthroughOverlay(
                        accent = accent,
                        onDismiss = onDismissGestureGuide
                    )
                }
            }

            // Compact, driving-safe Bottom Dock: Seek Bar + Controls
            ProgressSection(playbackState, positionFlow, accent, onSeekTo, externalPreviewMs = gestureScrubPositionMs)
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.Start),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PlayOrderButton(
                        mode = PlayOrderMode.from(playbackState.shuffleMode, playbackState.repeatMode),
                        accent = accent,
                        onClick = onPlayOrderClick
                    )
                    if (onFavoriteToggle != null) {
                        IconButton(onClick = onFavoriteToggle, modifier = Modifier.size(54.dp)) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                contentDescription = stringResource(
                                    if (isFavorite) R.string.action_unfavorite else R.string.action_favorite
                                ),
                                tint = if (isFavorite) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(26.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledIconButton(
                        onClick = {
                            coverTransition = CoverTransition.PREVIOUS_HORIZONTAL
                            onSkipPrevious()
                        },
                        enabled = playbackState.hasPrevious || playbackState.repeatMode == RepeatMode.ALL,
                        modifier = Modifier.size(66.dp),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = onBackground.copy(alpha = 0.10f),
                            contentColor = onBackground
                        )
                    ) {
                        Icon(
                            Icons.Default.SkipPrevious,
                            contentDescription = stringResource(R.string.action_previous),
                            modifier = Modifier.size(36.dp)
                        )
                    }
                    FilledIconButton(
                        onClick = onPlayPause,
                        modifier = Modifier.size(84.dp),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = accent,
                            contentColor = Color.White
                        )
                    ) {
                        if (perf.enableTransitions) {
                            Crossfade(targetState = playbackState.isPlaying, animationSpec = tween(180), label = "playPause") { playing ->
                                Icon(
                                    imageVector = if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = stringResource(if (playing) R.string.action_pause else R.string.action_play),
                                    modifier = Modifier.size(48.dp)
                                )
                            }
                        } else {
                            Icon(
                                imageVector = if (playbackState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = stringResource(if (playbackState.isPlaying) R.string.action_pause else R.string.action_play),
                                modifier = Modifier.size(48.dp)
                            )
                        }
                    }
                    FilledIconButton(
                        onClick = {
                            coverTransition = CoverTransition.NEXT_HORIZONTAL
                            onSkipNext()
                        },
                        enabled = playbackState.hasNext || playbackState.repeatMode == RepeatMode.ALL,
                        modifier = Modifier.size(66.dp),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = onBackground.copy(alpha = 0.10f),
                            contentColor = onBackground
                        )
                    ) {
                        Icon(
                            Icons.Default.SkipNext,
                            contentDescription = stringResource(R.string.action_next),
                            modifier = Modifier.size(36.dp)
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
                                .size(52.dp)
                                .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = stringResource(R.string.action_delete_file),
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GestureFeedbackHud(
    hud: GestureHudState,
    accent: Color,
    currentFolderName: String? = null
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF0A1322).copy(alpha = 0.88f),
        modifier = Modifier.border(1.dp, accent.copy(alpha = 0.50f), RoundedCornerShape(22.dp))
    ) {
        when (hud) {
            is GestureHudState.TrackSkip -> {
                Row(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (hud.action == HorizontalSwipeAction.NEXT) {
                            Icons.Default.SkipNext
                        } else {
                            Icons.Default.SkipPrevious
                        },
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(32.dp)
                    )
                    Text(
                        text = stringResource(
                            if (hud.action == HorizontalSwipeAction.NEXT) R.string.action_next else R.string.action_previous
                        ),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
            is GestureHudState.FolderSkip -> {
                val label = stringResource(
                    if (hud.action == HorizontalSwipeAction.NEXT) R.string.gesture_next_folder else R.string.gesture_prev_folder
                )
                val folderDisplay = currentFolderName?.takeIf { it.isNotBlank() }
                Row(
                    modifier = Modifier
                        .widthIn(min = 210.dp, max = 380.dp)
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(accent.copy(alpha = 0.18f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Folder,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = accent,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (folderDisplay != null) {
                            Text(
                                text = folderDisplay,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            is GestureHudState.PlayPauseToggle -> {
                Row(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (hud.isNowPlaying) Icons.Default.PlayArrow else Icons.Default.Pause,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(32.dp)
                    )
                    Text(
                        text = stringResource(if (hud.isNowPlaying) R.string.action_play else R.string.action_pause),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
            is GestureHudState.SeekScrub -> {
                val deltaSec = (hud.deltaMs / 1000L).toInt()
                val deltaSign = if (deltaSec >= 0) "+" else "-"
                val absSec = kotlin.math.abs(deltaSec)
                Row(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = if (hud.deltaMs >= 0L) Icons.Default.FastForward else Icons.Default.FastRewind,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(32.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "${formatTime(hud.targetMs)} / ${formatTime(hud.durationMs)}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "${deltaSign}${absSec}s",
                            style = MaterialTheme.typography.labelLarge,
                            color = accent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            is GestureHudState.Volume -> {
                val fraction = if (hud.max > 0) (hud.current.toFloat() / hud.max.toFloat()).coerceIn(0f, 1f) else 0f
                val percent = (fraction * 100f).roundToInt()
                val icon = when {
                    hud.current <= 0 -> Icons.AutoMirrored.Filled.VolumeOff
                    fraction < 0.5f -> Icons.AutoMirrored.Filled.VolumeDown
                    else -> Icons.AutoMirrored.Filled.VolumeUp
                }
                Column(
                    modifier = Modifier
                        .widthIn(min = 230.dp)
                        .padding(horizontal = 22.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(30.dp)
                        )
                        Text(
                            text = stringResource(R.string.gesture_volume_percent, percent),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    LinearProgressIndicator(
                        progress = { fraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = accent,
                        trackColor = Color.White.copy(alpha = 0.16f)
                    )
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
    onSeekTo: (Long) -> Unit,
    externalPreviewMs: Long? = null
) {
    val positionMs by positionFlow.collectAsState(initial = 0L)
    val duration = state.durationMs.coerceAtLeast(0L)
    val effectivePos = (externalPreviewMs ?: positionMs).coerceIn(0L, duration.coerceAtLeast(1L))
    val playerFraction = if (duration > 0) effectivePos.toFloat() / duration.toFloat() else 0f
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    val displayFraction = dragFraction ?: playerFraction
    val displayPositionMs = if (dragFraction != null) (dragFraction!! * duration).toLong() else effectivePos
    val onBackground = MaterialTheme.colorScheme.onBackground

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column {
            Slider(
                value = displayFraction,
                onValueChange = { dragFraction = it },
                onValueChangeFinished = {
                    dragFraction?.let { onSeekTo((it * duration).toLong()) }
                    dragFraction = null
                },
                modifier = Modifier.fillMaxWidth().height(32.dp),
                thumb = {
                    val isLite = LocalPerformanceProfile.current.isLite
                    Box(
                        Modifier
                            .size(22.dp)
                            .then(if (isLite) Modifier else Modifier.shadow(4.dp, CircleShape))
                            .background(Color.White, CircleShape)
                            .border(4.dp, accent, CircleShape)
                    )
                },
                track = { sliderState ->
                    SliderDefaults.Track(
                        sliderState = sliderState,
                        modifier = Modifier.height(8.dp),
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
                    formatTime(displayPositionMs),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    formatTime(duration),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PlayOrderButton(mode: PlayOrderMode, accent: Color, onClick: () -> Unit) {
    val enableTransitions = LocalPerformanceProfile.current.enableTransitions
    IconButton(onClick = onClick, modifier = Modifier.size(54.dp)) {
        val iconContent: @Composable (PlayOrderMode) -> Unit = { m ->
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
                modifier = Modifier.size(30.dp)
            )
        }
        if (enableTransitions) {
            AnimatedContent(
                targetState = mode,
                transitionSpec = {
                    (fadeIn(tween(200)) + scaleIn(tween(200), initialScale = 0.6f)) togetherWith
                        (fadeOut(tween(120)) + scaleOut(tween(120), targetScale = 0.6f))
                },
                label = "playOrder"
            ) { m -> iconContent(m) }
        } else {
            iconContent(mode)
        }
    }
}

private fun formatTime(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    return String.format("%02d:%02d", totalSeconds / 60, totalSeconds % 60)
}
