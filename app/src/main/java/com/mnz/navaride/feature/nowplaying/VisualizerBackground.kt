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
import com.mnz.navaride.ui.theme.NavaElectricCyan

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
        val corner = CornerRadius(2.dp.toPx(), 2.dp.toPx())
        val capCoreHeight = 2.5.dp.toPx()

        val isDefaultFallback = accent == Color(0xFF00E5FF) || accent == NavaElectricCyan

        // Vertical linear gradient: deep electric cobalt base -> vibrant electric blue -> bright neon cyan top tip
        val barColors = if (isDefaultFallback) {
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

        // 3-layer neon bloom peak caps
        val capAuraColor = if (isDefaultFallback) {
            Color(0xFF0077FF).copy(alpha = 0.35f)
        } else {
            lerp(accent, Color(0xFF0077FF), 0.4f).copy(alpha = 0.35f)
        }

        val capHaloColor = if (isDefaultFallback) {
            Color(0xFF00E5FF).copy(alpha = 0.75f)
        } else {
            accent.copy(alpha = 0.75f)
        }

        val capCoreColor = Color(0xFFE0FFFF)

        fun heightFor(level: Float) = (level * level * 0.45f + level * 0.55f) * maxHeight

        val auraPadX = 3.5.dp.toPx()
        val auraPadY = 2.dp.toPx()
        val haloPadX = 1.2.dp.toPx()
        val haloPadY = 0.8.dp.toPx()
        val auraCorner = CornerRadius(3.5.dp.toPx(), 3.5.dp.toPx())
        val haloCorner = CornerRadius(2.dp.toPx(), 2.dp.toPx())
        val coreCorner = CornerRadius(1.25.dp.toPx(), 1.25.dp.toPx())

        for (i in 0 until bands) {
            val x = i * slot + (slot - barWidth) / 2
            val level = smoothed[i]
            if (level >= 0.01f) {
                val h = heightFor(level)
                val top = size.height - h
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = barColors,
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
                val y = size.height - heightFor(peak) - capCoreHeight - 4.dp.toPx()

                // Layer 1: Wide outer aura glow
                drawRoundRect(
                    color = capAuraColor,
                    topLeft = Offset(x - auraPadX, y - auraPadY),
                    size = Size(barWidth + auraPadX * 2, capCoreHeight + auraPadY * 2),
                    cornerRadius = auraCorner
                )

                // Layer 2: Mid electric halo
                drawRoundRect(
                    color = capHaloColor,
                    topLeft = Offset(x - haloPadX, y - haloPadY),
                    size = Size(barWidth + haloPadX * 2, capCoreHeight + haloPadY * 2),
                    cornerRadius = haloCorner
                )

                // Layer 3: Crisp, ultra-bright white-cyan core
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
