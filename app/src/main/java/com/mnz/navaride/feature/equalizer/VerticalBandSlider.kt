package com.mnz.navaride.feature.equalizer

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Maps a vertical touch position to a value; top of the track is the maximum. */
fun valueFromTouch(y: Float, height: Float, padding: Float, min: Float, max: Float): Float {
    val usable = (height - 2 * padding).coerceAtLeast(1f)
    val fraction = 1f - ((y - padding) / usable).coerceIn(0f, 1f)
    return min + fraction * (max - min)
}

/** Maps a value to its vertical pixel position inside the padded track. */
fun yForValue(value: Float, height: Float, padding: Float, min: Float, max: Float): Float {
    val usable = (height - 2 * padding).coerceAtLeast(1f)
    val fraction = ((value - min) / (max - min)).coerceIn(0f, 1f)
    return padding + (1f - fraction) * usable
}

/** Thick vertical slider with a large thumb, sized for touch while driving. */
@Composable
fun VerticalBandSlider(
    value: Float,
    min: Float,
    max: Float,
    onValueChange: (Float) -> Unit,
    activeColor: Color,
    trackColor: Color = Color(0xFF2A394A),
    modifier: Modifier = Modifier,
    thumbRadius: Dp = 14.dp,
    trackWidth: Dp = 12.dp,
    width: Dp = 56.dp
) {
    val currentOnChange = rememberUpdatedState(onValueChange)
    Canvas(
        modifier = modifier
            .width(width)
            .fillMaxHeight()
            .pointerInput(min, max, thumbRadius) {
                awaitEachGesture {
                    val pad = thumbRadius.toPx()
                    val down = awaitFirstDown()
                    currentOnChange.value(valueFromTouch(down.position.y, size.height.toFloat(), pad, min, max))
                    drag(down.id) { change ->
                        currentOnChange.value(valueFromTouch(change.position.y, size.height.toFloat(), pad, min, max))
                        change.consume()
                    }
                }
            }
    ) {
        val pad = thumbRadius.toPx()
        val tw = trackWidth.toPx()
        val cx = size.width / 2
        val thumbY = yForValue(value, size.height, pad, min, max)
        val zeroY = yForValue(0f, size.height, pad, min, max)
        drawRoundRect(
            color = trackColor,
            topLeft = Offset(cx - tw / 2, pad),
            size = Size(tw, size.height - 2 * pad),
            cornerRadius = CornerRadius(tw / 2, tw / 2)
        )
        // Subtle 0.5.dp inner highlight
        drawRoundRect(
            color = Color.White.copy(alpha = 0.12f),
            topLeft = Offset(cx - tw / 2, pad),
            size = Size(tw, size.height - 2 * pad),
            cornerRadius = CornerRadius(tw / 2, tw / 2),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 0.5.dp.toPx())
        )
        val top = minOf(thumbY, zeroY)
        drawRoundRect(
            color = activeColor,
            topLeft = Offset(cx - tw / 2, top),
            size = Size(tw, kotlin.math.abs(thumbY - zeroY).coerceAtLeast(1f)),
            cornerRadius = CornerRadius(tw / 2, tw / 2)
        )
        // zero line marker
        drawRoundRect(
            color = trackColor.copy(alpha = 1f),
            topLeft = Offset(cx - tw, zeroY - 1.5f),
            size = Size(tw * 2, 3f),
            cornerRadius = CornerRadius(1.5f, 1.5f)
        )
        // Console-style fader cap: thumb touch area 48.dp wide, dark body, light edge and a neon line across
        val capW = 48.dp.toPx()
        val capH = thumbRadius.toPx() * 2f
        val capCorner = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        val capTopLeft = Offset(cx - capW / 2, thumbY - capH / 2)
        drawRoundRect(
            color = activeColor.copy(alpha = 0.22f),
            topLeft = Offset(capTopLeft.x - 3.dp.toPx(), capTopLeft.y - 3.dp.toPx()),
            size = Size(capW + 6.dp.toPx(), capH + 6.dp.toPx()),
            cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
        )
        drawRoundRect(color = Color(0xFF1C2740), topLeft = capTopLeft, size = Size(capW, capH), cornerRadius = capCorner)
        drawRoundRect(
            color = Color.White.copy(alpha = 0.22f),
            topLeft = capTopLeft,
            size = Size(capW, capH),
            cornerRadius = capCorner,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
        )
        drawRoundRect(
            color = activeColor,
            topLeft = Offset(cx - capW * 0.36f, thumbY - 1.5.dp.toPx()),
            size = Size(capW * 0.72f, 3.dp.toPx()),
            cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
        )
    }
}
