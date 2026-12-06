package com.mnz.navaride.feature.equalizer

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.mnz.navaride.R
import com.mnz.navaride.audio.effects.BalanceFaderState
import com.mnz.navaride.audio.effects.computeSpeakerWeights
import kotlin.math.abs

@Composable
fun BalanceFaderPane(
    state: BalanceFaderState,
    isLeftHandDrive: Boolean,
    onPositionChange: (balance: Float, fader: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(top = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left / Primary Stage: Clean interactive 4-seat car cabin pad (always physical LTR)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
                modifier = Modifier
                    .weight(1.15f)
                    .fillMaxHeight(),
                contentAlignment = Alignment.Center
            ) {
                CarCabinTouchPad(
                    balance = state.balance,
                    fader = state.fader,
                    accentColor = primary,
                    seatOutlineColor = onSurfaceVariant,
                    onPositionChange = onPositionChange,
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(0.92f, matchHeightConstraintsFirst = true)
                )
            }
        }

        // Right Panel: Readouts, Quick Seat Focus Presets & Compatibility Info
        Column(
            modifier = Modifier
                .weight(0.95f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Readout Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val balanceText = when {
                        state.balanceStep < 0 -> stringResource(R.string.balance_value_left, -state.balanceStep)
                        state.balanceStep > 0 -> stringResource(R.string.balance_value_right, state.balanceStep)
                        else -> stringResource(R.string.balance_center)
                    }
                    val faderText = when {
                        state.faderStep > 0 -> stringResource(R.string.fader_value_front, state.faderStep)
                        state.faderStep < 0 -> stringResource(R.string.fader_value_rear, -state.faderStep)
                        else -> stringResource(R.string.balance_center)
                    }

                    AxisReadoutRow(
                        label = stringResource(R.string.balance_label),
                        value = balanceText,
                        normalized = state.balance,
                        accentColor = primary,
                        textColor = onSurface
                    )
                    AxisReadoutRow(
                        label = stringResource(R.string.fader_label),
                        value = faderText,
                        normalized = state.fader,
                        accentColor = primary,
                        textColor = onSurface
                    )
                }
            }

            // Quick Focus Presets (1-tap while driving)
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.balance_presets_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PresetButton(
                            label = stringResource(R.string.balance_preset_all),
                            selected = state.isCentered,
                            onClick = { onPositionChange(0f, 0f) },
                            modifier = Modifier.weight(1f)
                        )
                        val driverBal = if (isLeftHandDrive) -0.6f else 0.6f
                        PresetButton(
                            label = stringResource(R.string.balance_preset_driver),
                            selected = abs(state.balance - driverBal) < 0.08f && abs(state.fader - 0.6f) < 0.08f,
                            onClick = { onPositionChange(driverBal, 0.6f) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PresetButton(
                            label = stringResource(R.string.balance_preset_front),
                            selected = abs(state.balance) < 0.08f && abs(state.fader - 0.8f) < 0.08f,
                            onClick = { onPositionChange(0f, 0.8f) },
                            modifier = Modifier.weight(1f)
                        )
                        PresetButton(
                            label = stringResource(R.string.balance_preset_rear),
                            selected = abs(state.balance) < 0.08f && abs(state.fader + 0.8f) < 0.08f,
                            onClick = { onPositionChange(0f, -0.8f) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Honest stereo vs 4-channel hardware DSP note
            Text(
                text = stringResource(R.string.balance_fader_hardware_note),
                style = MaterialTheme.typography.bodySmall,
                color = onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}

@Composable
private fun PresetButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    }
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier
            .height(48.dp)
            .border(1.dp, borderColor, RoundedCornerShape(14.dp)),
        shape = RoundedCornerShape(14.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun AxisReadoutRow(
    label: String,
    value: String,
    normalized: Float,
    accentColor: Color,
    textColor: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = textColor
            )
        }
        // Lightweight centered indicator bar
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
        ) {
            drawRect(color = accentColor.copy(alpha = 0.14f))
            val centerX = size.width / 2f
            val targetX = centerX + normalized.coerceIn(-1f, 1f) * (size.width / 2f)
            val startX = minOf(centerX, targetX)
            val width = abs(targetX - centerX).coerceAtLeast(3.dp.toPx())
            drawRoundRect(
                color = accentColor,
                topLeft = Offset(startX, 0f),
                size = Size(width, size.height),
                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
            )
        }
    }
}

@Composable
private fun CarCabinTouchPad(
    balance: Float,
    fader: Float,
    accentColor: Color,
    seatOutlineColor: Color,
    onPositionChange: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val latestOnPositionChange by rememberUpdatedState(onPositionChange)
    val weights = computeSpeakerWeights(balance, fader)

    fun mapOffsetToStage(offset: Offset, size: androidx.compose.ui.unit.IntSize) {
        if (size.width <= 0 || size.height <= 0) return
        val padX = size.width * 0.14f
        val padY = size.height * 0.12f
        val usableW = (size.width - 2f * padX).coerceAtLeast(1f)
        val usableH = (size.height - 2f * padY).coerceAtLeast(1f)

        var b = (((offset.x - padX) / usableW) * 2f - 1f).coerceIn(-1f, 1f)
        var f = (1f - ((offset.y - padY) / usableH) * 2f).coerceIn(-1f, 1f)

        // Gentle magnetic snap to center when near origin
        if (abs(b) < 0.06f && abs(f) < 0.06f) {
            b = 0f
            f = 0f
        }
        latestOnPositionChange(b, f)
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF0A121E).copy(alpha = 0.55f))
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    mapOffsetToStage(offset, size)
                }
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { offset -> mapOffsetToStage(offset, size) },
                    onDrag = { change, _ ->
                        change.consume()
                        mapOffsetToStage(change.position, size)
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val padX = w * 0.14f
            val padY = h * 0.12f
            val center = Offset(w / 2f, h / 2f)

            // 1. Subtle cabin silhouette + windshield arc (Front indicator)
            val cabinRectTopLeft = Offset(w * 0.08f, h * 0.06f)
            val cabinSize = Size(w * 0.84f, h * 0.88f)
            drawRoundRect(
                color = seatOutlineColor.copy(alpha = 0.18f),
                topLeft = cabinRectTopLeft,
                size = cabinSize,
                cornerRadius = CornerRadius(w * 0.18f, w * 0.18f),
                style = Stroke(width = 1.5.dp.toPx())
            )
            val windshield = Path().apply {
                moveTo(w * 0.24f, h * 0.11f)
                quadraticTo(w * 0.5f, h * 0.04f, w * 0.76f, h * 0.11f)
            }
            drawPath(
                path = windshield,
                color = accentColor.copy(alpha = 0.35f),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            )

            // 2. Subtle center crosshairs & origin ring
            drawLine(
                color = seatOutlineColor.copy(alpha = 0.15f),
                start = Offset(padX, center.y),
                end = Offset(w - padX, center.y),
                strokeWidth = 1.dp.toPx()
            )
            drawLine(
                color = seatOutlineColor.copy(alpha = 0.15f),
                start = Offset(center.x, padY),
                end = Offset(center.x, h - padY),
                strokeWidth = 1.dp.toPx()
            )
            drawCircle(
                color = seatOutlineColor.copy(alpha = 0.35f),
                radius = 7.dp.toPx(),
                center = center,
                style = Stroke(width = 1.2.dp.toPx())
            )
            drawCircle(
                color = seatOutlineColor.copy(alpha = 0.55f),
                radius = 2.2.dp.toPx(),
                center = center
            )

            // 3. Four sculpted top-down car seats with dynamic speaker intensity glow
            val seatW = w * 0.26f
            val seatH = h * 0.28f
            val leftColX = w * 0.16f
            val rightColX = w * 0.58f
            val frontRowY = h * 0.17f
            val rearRowY = h * 0.56f

            drawCarSeat(Offset(leftColX, frontRowY), Size(seatW, seatH), weights.frontLeft, accentColor, seatOutlineColor)
            drawCarSeat(Offset(rightColX, frontRowY), Size(seatW, seatH), weights.frontRight, accentColor, seatOutlineColor)
            drawCarSeat(Offset(leftColX, rearRowY), Size(seatW, seatH), weights.rearLeft, accentColor, seatOutlineColor)
            drawCarSeat(Offset(rightColX, rearRowY), Size(seatW, seatH), weights.rearRight, accentColor, seatOutlineColor)

            // 4. Draggable sound-focus reticle & radial sound field
            val reticleX = padX + ((balance.coerceIn(-1f, 1f) + 1f) * 0.5f) * (w - 2f * padX)
            val reticleY = padY + ((1f - fader.coerceIn(-1f, 1f)) * 0.5f) * (h - 2f * padY)
            val reticleCenter = Offset(reticleX, reticleY)

            val glowRadius = (minOf(w, h) * 0.26f).coerceAtLeast(36.dp.toPx())
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.42f),
                        accentColor.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = reticleCenter,
                    radius = glowRadius
                ),
                radius = glowRadius,
                center = reticleCenter
            )

            val ringRadius = 15.dp.toPx()
            drawCircle(
                color = Color(0xFF0A1525).copy(alpha = 0.85f),
                radius = ringRadius,
                center = reticleCenter
            )
            drawCircle(
                color = accentColor,
                radius = ringRadius,
                center = reticleCenter,
                style = Stroke(width = 2.5.dp.toPx())
            )
            // Crosshair ticks
            val tickIn = 6.dp.toPx()
            val tickOut = 20.dp.toPx()
            val tickStroke = 2.dp.toPx()
            drawLine(accentColor, Offset(reticleX - tickOut, reticleY), Offset(reticleX - tickIn, reticleY), tickStroke, StrokeCap.Round)
            drawLine(accentColor, Offset(reticleX + tickIn, reticleY), Offset(reticleX + tickOut, reticleY), tickStroke, StrokeCap.Round)
            drawLine(accentColor, Offset(reticleX, reticleY - tickOut), Offset(reticleX, reticleY - tickIn), tickStroke, StrokeCap.Round)
            drawLine(accentColor, Offset(reticleX, reticleY + tickIn), Offset(reticleX, reticleY + tickOut), tickStroke, StrokeCap.Round)
            drawCircle(
                color = Color.White,
                radius = 3.5.dp.toPx(),
                center = reticleCenter
            )
        }
    }
}

private fun DrawScope.drawCarSeat(
    topLeft: Offset,
    size: Size,
    weight: Float,
    accentColor: Color,
    neutralOutline: Color
) {
    val activeAlpha = (0.20f + 0.75f * weight.coerceIn(0f, 1f))
    val strokeColor = if (weight > 0.55f) {
        accentColor.copy(alpha = activeAlpha)
    } else {
        neutralOutline.copy(alpha = 0.35f + 0.35f * weight)
    }
    val fillColor = accentColor.copy(alpha = 0.04f + 0.16f * weight)
    val strokePx = 1.8.dp.toPx()

    // Seat cushion
    val cushionCorner = CornerRadius(size.width * 0.22f, size.width * 0.22f)
    drawRoundRect(
        color = fillColor,
        topLeft = topLeft,
        size = Size(size.width, size.height * 0.74f),
        cornerRadius = cushionCorner
    )
    drawRoundRect(
        color = strokeColor,
        topLeft = topLeft,
        size = Size(size.width, size.height * 0.74f),
        cornerRadius = cushionCorner,
        style = Stroke(width = strokePx)
    )

    // Backrest bar
    val backrestTop = topLeft.y + size.height * 0.66f
    drawRoundRect(
        color = fillColor,
        topLeft = Offset(topLeft.x + size.width * 0.06f, backrestTop),
        size = Size(size.width * 0.88f, size.height * 0.24f),
        cornerRadius = CornerRadius(size.width * 0.14f, size.width * 0.14f)
    )
    drawRoundRect(
        color = strokeColor,
        topLeft = Offset(topLeft.x + size.width * 0.06f, backrestTop),
        size = Size(size.width * 0.88f, size.height * 0.24f),
        cornerRadius = CornerRadius(size.width * 0.14f, size.width * 0.14f),
        style = Stroke(width = strokePx)
    )

    // Headrest pill
    val headrestW = size.width * 0.50f
    val headrestH = size.height * 0.16f
    drawRoundRect(
        color = strokeColor,
        topLeft = Offset(topLeft.x + (size.width - headrestW) / 2f, topLeft.y + size.height * 0.82f),
        size = Size(headrestW, headrestH),
        cornerRadius = CornerRadius(headrestH / 2f, headrestH / 2f),
        style = Stroke(width = strokePx)
    )
}
