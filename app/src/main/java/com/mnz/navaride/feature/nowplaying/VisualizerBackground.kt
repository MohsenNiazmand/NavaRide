package com.mnz.navaride.feature.nowplaying

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.mnz.navaride.audio.visualizer.VisualizerBus
import com.mnz.navaride.core.perf.LocalPerformanceProfile
import com.mnz.navaride.ui.theme.NavaElectricCyan

/**
 * Sharp spectrum bars with falling peak caps, drawn behind the Home screen. The levels come from
 * the player's audio pipeline, so they follow the music regardless of the volume setting.
 *
 * Adapts FPS, band count, and draw complexity to [LocalPerformanceProfile], and disables FFT
 * analysis completely whenever the composable is disposed or the activity stops.
 */
@Composable
fun VisualizerBackground(isPlaying: Boolean, accent: Color, modifier: Modifier = Modifier) {
    val perf = LocalPerformanceProfile.current
    if (!perf.enableVisualizer) return

    val lifecycleOwner = LocalLifecycleOwner.current
    var isStarted by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }

    DisposableEffect(lifecycleOwner, perf.visualizerFps) {
        VisualizerBus.targetFps = perf.visualizerFps
        VisualizerBus.enabled = isStarted
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    isStarted = true
                    VisualizerBus.enabled = true
                }
                Lifecycle.Event.ON_STOP -> {
                    isStarted = false
                    VisualizerBus.enabled = false
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            VisualizerBus.enabled = false
        }
    }

    val bands = perf.visualizerBands.coerceIn(8, VisualizerBus.BANDS)
    val frameIntervalNanos = 1_000_000_000L / perf.visualizerFps.coerceIn(10, 60)
    val smoothed = remember(bands) { FloatArray(bands) }
    val peaks = remember(bands) { FloatArray(bands) }
    var frame by remember { mutableLongStateOf(0L) }

    LaunchedEffect(isPlaying, isStarted, bands, frameIntervalNanos) {
        if (!isStarted) return@LaunchedEffect
        var last = 0L
        val srcBands = VisualizerBus.BANDS
        val groupSize = (srcBands / bands).coerceAtLeast(1)
        while (true) {
            withFrameNanos { now ->
                if (now - last >= frameIntervalNanos) {
                    last = now
                    val target = if (isPlaying) VisualizerBus.levels.value else null
                    for (i in 0 until bands) {
                        val t = if (target == null) {
                            0f
                        } else if (groupSize == 1) {
                            target.getOrNull(i) ?: 0f
                        } else {
                            val start = i * groupSize
                            val end = minOf(start + groupSize, target.size)
                            var sum = 0f
                            for (k in start until end) sum += target[k]
                            if (end > start) sum / (end - start) else 0f
                        }
                        smoothed[i] = if (t > smoothed[i]) smoothed[i] + (t - smoothed[i]) * 0.8f
                        else smoothed[i] * 0.86f
                        peaks[i] = if (smoothed[i] > peaks[i]) smoothed[i] else (peaks[i] - 0.014f).coerceAtLeast(0f)
                    }
                    frame++
                }
            }
            if (!isPlaying && smoothed.all { it < 0.01f } && peaks.all { it < 0.01f }) break
        }
    }

    val isDefaultFallback = accent == Color(0xFF00E5FF) || accent == NavaElectricCyan
    val barColors = remember(accent) {
        if (isDefaultFallback) {
            listOf(
                Color(0xFF00F0FF),
                Color(0xFF0099FF).copy(alpha = 0.75f),
                Color(0xFF0051FF).copy(alpha = 0.25f)
            )
        } else {
            listOf(
                lerp(accent, Color(0xFFE0FFFF), 0.75f),
                accent.copy(alpha = 0.75f),
                lerp(accent, Color(0xFF0051FF), 0.35f).copy(alpha = 0.25f)
            )
        }
    }
    val liteBarColor = remember(accent) {
        if (isDefaultFallback) Color(0xFF00B8FF).copy(alpha = 0.48f)
        else accent.copy(alpha = 0.48f)
    }
    val capAuraColor = remember(accent) {
        if (isDefaultFallback) Color(0xFF0077FF).copy(alpha = 0.35f)
        else lerp(accent, Color(0xFF0077FF), 0.4f).copy(alpha = 0.35f)
    }
    val capHaloColor = remember(accent) {
        if (isDefaultFallback) Color(0xFF00E5FF).copy(alpha = 0.75f)
        else accent.copy(alpha = 0.75f)
    }
    val capCoreColor = Color(0xFFE0FFFF)
    val liteCapColor = capCoreColor.copy(alpha = 0.85f)
    val isLite = perf.isLite

    // Isolated graphicsLayer so visualizer ticks only invalidate this layer, not the whole Home screen.
    Spacer(
        modifier = modifier
            .graphicsLayer { }
            .drawWithCache {
                val slot = size.width / bands
                val barWidth = slot * 0.56f
                val maxHeight = size.height * 0.45f
                val corner = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                val capCoreHeight = 2.5.dp.toPx()
                val capGap = 4.dp.toPx()
                val barBrush = if (isLite) null else Brush.verticalGradient(
                    colors = barColors,
                    startY = size.height - maxHeight,
                    endY = size.height
                )
                val auraPadX = 3.5.dp.toPx()
                val auraPadY = 2.dp.toPx()
                val haloPadX = 1.2.dp.toPx()
                val haloPadY = 0.8.dp.toPx()
                val haloCorner = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                val coreCorner = CornerRadius(1.25.dp.toPx(), 1.25.dp.toPx())

                fun heightFor(level: Float) = (level * level * 0.45f + level * 0.55f) * maxHeight

                onDrawBehind {
                    frame // read to redraw on every update
                    for (i in 0 until bands) {
                        val x = i * slot + (slot - barWidth) / 2
                        val level = smoothed[i]
                        if (level >= 0.01f) {
                            val h = heightFor(level)
                            val top = size.height - h
                            if (isLite || barBrush == null) {
                                drawRect(
                                    color = liteBarColor,
                                    topLeft = Offset(x, top),
                                    size = Size(barWidth, h)
                                )
                            } else {
                                drawRoundRect(
                                    brush = barBrush,
                                    topLeft = Offset(x, top),
                                    size = Size(barWidth, h),
                                    cornerRadius = corner
                                )
                            }
                        }
                        val peak = peaks[i]
                        if (peak >= 0.02f) {
                            val y = size.height - heightFor(peak) - capCoreHeight - capGap
                            if (isLite) {
                                // Single cheap rect cap in Lite mode (no aura/halo/rounded corners)
                                drawRect(
                                    color = liteCapColor,
                                    topLeft = Offset(x, y),
                                    size = Size(barWidth, capCoreHeight)
                                )
                            } else {
                                drawRect(
                                    color = capAuraColor,
                                    topLeft = Offset(x - auraPadX, y - auraPadY),
                                    size = Size(barWidth + auraPadX * 2, capCoreHeight + auraPadY * 2)
                                )
                                drawRoundRect(
                                    color = capHaloColor,
                                    topLeft = Offset(x - haloPadX, y - haloPadY),
                                    size = Size(barWidth + haloPadX * 2, capCoreHeight + haloPadY * 2),
                                    cornerRadius = haloCorner
                                )
                                drawRoundRect(
                                    color = capCoreColor,
                                    topLeft = Offset(x, y),
                                    size = Size(barWidth, capCoreHeight),
                                    cornerRadius = coreCorner
                                )
                            }
                        }
                    }
                }
            }
    )
}
