package com.mnz.navaride.feature.nowplaying

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.withFrameNanos
import com.mnz.navaride.audio.visualizer.VisualizerBus

private val FireAmber = Color(0xFFFFB347)
private val FireRed = Color(0xFFFF4B2B)
private val FireBase = Color(0xFF873BFF)

/**
 * Soft spectrum bars drawn behind the Home screen. The levels come from the player's audio
 * pipeline, so they follow the music regardless of the volume setting.
 */
@Composable
fun VisualizerBackground(isPlaying: Boolean, modifier: Modifier = Modifier) {
    val bands = VisualizerBus.BANDS
    val smoothed = remember { FloatArray(bands) }
    var frame by remember { mutableLongStateOf(0L) }

    LaunchedEffect(isPlaying) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (now - last >= 33_000_000L) {
                    last = now
                    val target = if (isPlaying) VisualizerBus.levels.value else null
                    for (i in 0 until bands) {
                        val t = target?.getOrNull(i) ?: 0f
                        smoothed[i] = if (t > smoothed[i]) smoothed[i] + (t - smoothed[i]) * 0.6f
                        else smoothed[i] * 0.88f
                    }
                    frame++
                }
            }
            if (!isPlaying && smoothed.all { it < 0.01f }) break
        }
    }

    Canvas(modifier = modifier) {
        frame // read to redraw on every update
        val gap = size.width / bands * 0.35f
        val barWidth = size.width / bands - gap
        val maxHeight = size.height * 0.38f
        for (i in 0 until bands) {
            val level = smoothed[i]
            if (level < 0.01f) continue
            val h = (level * level * 0.5f + level * 0.5f) * maxHeight
            val x = i * (barWidth + gap) + gap / 2
            val top = size.height - h
            // Fire gradient: amber tip -> orange-red body -> deep purple base
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(FireAmber.copy(alpha = 0.55f), FireRed.copy(alpha = 0.38f), FireBase.copy(alpha = 0.14f)),
                    startY = top,
                    endY = size.height
                ),
                topLeft = Offset(x, top),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(barWidth / 2, barWidth / 2)
            )
            // Bright cap on the bar tip
            drawRoundRect(
                color = FireAmber.copy(alpha = 0.85f * level.coerceAtMost(1f)),
                topLeft = Offset(x, top),
                size = Size(barWidth, (barWidth * 0.45f).coerceAtMost(h)),
                cornerRadius = CornerRadius(barWidth / 2, barWidth / 2)
            )
        }
    }
}
