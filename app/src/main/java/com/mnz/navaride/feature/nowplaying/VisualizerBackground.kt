package com.mnz.navaride.feature.nowplaying

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.mnz.navaride.audio.visualizer.VisualizerBus

/**
 * Sharp spectrum bars with falling peak caps, drawn behind the Home screen. The levels come from
 * the player's audio pipeline, so they follow the music regardless of the volume setting.
 */
@Composable
fun VisualizerBackground(isPlaying: Boolean, accent: Color, modifier: Modifier = Modifier) {
    val bands = VisualizerBus.BANDS
    val smoothed = remember { FloatArray(bands) }
    val peaks = remember { FloatArray(bands) }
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
                        smoothed[i] = if (t > smoothed[i]) smoothed[i] + (t - smoothed[i]) * 0.8f
                        else smoothed[i] * 0.86f
                        // Peak caps jump up with the bar and fall slowly
                        peaks[i] = if (smoothed[i] > peaks[i]) smoothed[i] else (peaks[i] - 0.012f).coerceAtLeast(0f)
                    }
                    frame++
                }
            }
            if (!isPlaying && smoothed.all { it < 0.01f } && peaks.all { it < 0.01f }) break
        }
    }

    Canvas(modifier = modifier) {
        frame // read to redraw on every update
        val slot = size.width / bands
        val barWidth = slot * 0.56f
        val maxHeight = size.height * 0.45f
        val corner = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
        val capHeight = 3.dp.toPx()
        val tip = lerp(accent, Color.White, 0.85f)
        val peakColor = lerp(accent, Color.White, 0.6f)

        fun heightFor(level: Float) = (level * level * 0.45f + level * 0.55f) * maxHeight

        for (i in 0 until bands) {
            val x = i * slot + (slot - barWidth) / 2
            val level = smoothed[i]
            if (level >= 0.01f) {
                val h = heightFor(level)
                val top = size.height - h
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(tip.copy(alpha = 0.85f), accent.copy(alpha = 0.55f), accent.copy(alpha = 0.08f)),
                        startY = top,
                        endY = size.height
                    ),
                    topLeft = Offset(x, top),
                    size = Size(barWidth, h),
                    cornerRadius = corner
                )
            }
            val peak = peaks[i]
            if (peak >= 0.02f) {
                val y = size.height - heightFor(peak) - capHeight - 3.dp.toPx()
                drawRoundRect(
                    color = peakColor.copy(alpha = 0.9f),
                    topLeft = Offset(x, y),
                    size = Size(barWidth, capHeight),
                    cornerRadius = corner
                )
            }
        }
    }
}
