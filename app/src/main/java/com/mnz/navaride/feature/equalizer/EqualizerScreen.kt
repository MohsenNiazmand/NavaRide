package com.mnz.navaride.feature.equalizer

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.mnz.navaride.R
import com.mnz.navaride.audio.effects.EqPreset
import com.mnz.navaride.audio.effects.EqualizerCapability
import com.mnz.navaride.audio.effects.EqualizerManager
import kotlin.math.roundToInt

@Composable
fun EqualizerScreen(
    manager: EqualizerManager,
    isLeftHandDrive: Boolean = true
) {
    val capability by manager.capability.collectAsState()
    val levels by manager.bandLevels.collectAsState()
    val selectedPreset by manager.preset.collectAsState()
    val balanceFader by manager.balanceFader.collectAsState()
    var activeSubTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Equalizer, 1 = Balance/Fader
    var showPresetDialog by remember { mutableStateOf(false) }

    val allPresets = remember { EqPreset.entries }
    val isEqFlat = selectedPreset == EqPreset.FLAT && levels.all { it == 0 }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Single unified cockpit control bar: Segmented Mode Switcher (left) + Preset Stepper & Subtle Reset (right)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            SegmentedModeSwitcher(
                selectedIndex = activeSubTab,
                leftLabel = stringResource(R.string.equalizer_tab_eq),
                rightLabel = stringResource(R.string.equalizer_tab_balance_fader),
                onSelect = { activeSubTab = it }
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (activeSubTab == 0 && capability is EqualizerCapability.Available) {
                    PresetStepperPill(
                        presetLabel = stringResource(presetLabelRes(selectedPreset)),
                        onPrevious = {
                            val idx = allPresets.indexOf(selectedPreset).coerceAtLeast(0)
                            val prev = allPresets[(idx - 1 + allPresets.size) % allPresets.size]
                            manager.applyPreset(prev)
                        },
                        onNext = {
                            val idx = allPresets.indexOf(selectedPreset).coerceAtLeast(0)
                            val next = allPresets[(idx + 1) % allPresets.size]
                            manager.applyPreset(next)
                        },
                        onOpenPicker = { showPresetDialog = true }
                    )
                }

                val canReset = if (activeSubTab == 1) !balanceFader.isCentered else !isEqFlat
                QuietResetButton(
                    enabled = canReset,
                    onClick = {
                        if (activeSubTab == 1) manager.resetBalanceFader() else manager.reset()
                    }
                )
            }
        }

        if (activeSubTab == 1) {
            BalanceFaderPane(
                state = balanceFader,
                isLeftHandDrive = isLeftHandDrive,
                onPositionChange = { b, f -> manager.setBalanceFader(b, f) },
                modifier = Modifier.weight(1f)
            )
        } else {
            when (val cap = capability) {
                is EqualizerCapability.Unsupported -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.equalizer_unsupported),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
                is EqualizerCapability.Available -> {
                    val minMb = cap.bands.firstOrNull()?.minMilliBel?.toFloat() ?: -1200f
                    val maxMb = cap.bands.firstOrNull()?.maxMilliBel?.toFloat() ?: 1200f
                    val active = MaterialTheme.colorScheme.primary
                    val track = Color(0xFF243447)
                    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

                    // Recessed studio-console EQ stage with extra vertical breathing room
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.20f),
                                shape = RoundedCornerShape(24.dp)
                            )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp, vertical = 16.dp)
                        ) {
                            // dB readouts
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 10.dp)
                            ) {
                                cap.bands.forEachIndexed { index, _ ->
                                    val mb = levels.getOrNull(index) ?: 0
                                    val db = mb / 100f
                                    val valueColor = when {
                                        mb > 0 -> active
                                        mb < 0 -> MaterialTheme.colorScheme.onSurface
                                        else -> onSurfaceVariant.copy(alpha = 0.75f)
                                    }
                                    Text(
                                        text = stringResource(R.string.equalizer_gain_value, db),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (mb != 0) FontWeight.SemiBold else FontWeight.Normal,
                                        color = valueColor,
                                        modifier = Modifier.weight(1f),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }

                            // Smooth Bezier EQ response curve + soft gradient fill + 10 vertical band sliders
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val pad = 16.dp.toPx()
                                    val zeroY = yForValue(0f, size.height, pad, minMb, maxMb)

                                    // 0 dB hairline reference across the console
                                    drawLine(
                                        color = onSurfaceVariant.copy(alpha = 0.18f),
                                        start = Offset(12.dp.toPx(), zeroY),
                                        end = Offset(size.width - 12.dp.toPx(), zeroY),
                                        strokeWidth = 1.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                                    )

                                    val n = cap.bands.size
                                    if (n >= 2) {
                                        val points = List(n) { i ->
                                            Offset(
                                                x = size.width * (i + 0.5f) / n,
                                                y = yForValue((levels.getOrNull(i) ?: 0).toFloat(), size.height, pad, minMb, maxMb)
                                            )
                                        }
                                        val curvePath = Path().apply {
                                            moveTo(points.first().x, points.first().y)
                                            for (i in 0 until points.size - 1) {
                                                val p0 = points[i]
                                                val p1 = points[i + 1]
                                                val midX = (p0.x + p1.x) * 0.5f
                                                cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                                            }
                                        }

                                        val fillPath = Path().apply {
                                            addPath(curvePath)
                                            lineTo(points.last().x, zeroY)
                                            lineTo(points.first().x, zeroY)
                                            close()
                                        }
                                        drawPath(
                                            path = fillPath,
                                            brush = Brush.verticalGradient(
                                                colors = listOf(
                                                    active.copy(alpha = 0.22f),
                                                    active.copy(alpha = 0.03f),
                                                    active.copy(alpha = 0.16f)
                                                ),
                                                startY = pad,
                                                endY = size.height - pad
                                            )
                                        )
                                        drawPath(
                                            path = curvePath,
                                            color = active.copy(alpha = 0.75f),
                                            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                                        )
                                    }
                                }

                                Row(modifier = Modifier.fillMaxSize()) {
                                    cap.bands.forEachIndexed { index, _ ->
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            VerticalBandSlider(
                                                value = (levels.getOrNull(index) ?: 0).toFloat(),
                                                min = minMb,
                                                max = maxMb,
                                                onValueChange = { manager.setBandGain(index, it.roundToInt()) },
                                                activeColor = active,
                                                trackColor = track
                                            )
                                        }
                                    }
                                }
                            }

                            // Frequency labels
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 10.dp)
                            ) {
                                cap.bands.forEach { band ->
                                    Text(
                                        text = if (band.centerHz >= 1000) {
                                            stringResource(R.string.equalizer_band_label_khz, band.centerHz / 1000)
                                        } else {
                                            stringResource(R.string.equalizer_band_label, band.centerHz)
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = onSurfaceVariant,
                                        modifier = Modifier.weight(1f),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPresetDialog) {
        PresetPickerDialog(
            presets = allPresets,
            selectedPreset = selectedPreset,
            onSelect = { preset ->
                manager.applyPreset(preset)
                showPresetDialog = false
            },
            onDismiss = { showPresetDialog = false }
        )
    }
}

@Composable
private fun SegmentedModeSwitcher(
    selectedIndex: Int,
    leftLabel: String,
    rightLabel: String,
    onSelect: (Int) -> Unit
) {
    val containerShape = RoundedCornerShape(16.dp)
    val pillShape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .height(50.dp)
            .clip(containerShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f), containerShape)
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        listOf(leftLabel, rightLabel).forEachIndexed { index, label ->
            val selected = selectedIndex == index
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .clip(pillShape)
                    .background(
                        if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                        else Color.Transparent
                    )
                    .then(
                        if (selected) Modifier.border(
                            1.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                            pillShape
                        ) else Modifier
                    )
                    .clickable { onSelect(index) }
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PresetStepperPill(
    presetLabel: String,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onOpenPicker: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .height(50.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f), shape),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onPrevious, modifier = Modifier.size(46.dp)) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onOpenPicker)
                .padding(horizontal = 10.dp)
                .widthIn(min = 120.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.GraphicEq,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = presetLabel,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
        IconButton(onClick = onNext, modifier = Modifier.size(46.dp)) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun QuietResetButton(
    enabled: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    val contentColor = if (enabled) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
    }
    Row(
        modifier = Modifier
            .height(50.dp)
            .clip(shape)
            .background(
                if (enabled) MaterialTheme.colorScheme.surface
                else MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
            )
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = if (enabled) 0.30f else 0.14f),
                shape = shape
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = Icons.Default.RestartAlt,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = stringResource(R.string.equalizer_reset),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Medium,
            color = contentColor
        )
    }
}

@Composable
private fun PresetPickerDialog(
    presets: List<EqPreset>,
    selectedPreset: EqPreset,
    onSelect: (EqPreset) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .widthIn(min = 420.dp, max = 560.dp)
                .border(
                    1.dp,
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                    RoundedCornerShape(24.dp)
                )
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = stringResource(R.string.equalizer_preset_picker_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                // Clean 3-column grid of large car-friendly preset tiles
                presets.chunked(3).forEach { rowPresets ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowPresets.forEach { preset ->
                            val selected = preset == selectedPreset
                            val tileShape = RoundedCornerShape(14.dp)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .clip(tileShape)
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
                                    )
                                    .border(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
                                        shape = tileShape
                                    )
                                    .clickable { onSelect(preset) }
                                    .padding(horizontal = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(presetLabelRes(preset)),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                        repeat(3 - rowPresets.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

private fun presetLabelRes(preset: EqPreset): Int = when (preset) {
    EqPreset.FLAT -> R.string.preset_flat
    EqPreset.POP -> R.string.preset_pop
    EqPreset.ROCK -> R.string.preset_rock
    EqPreset.JAZZ -> R.string.preset_jazz
    EqPreset.CLASSICAL -> R.string.preset_classical
    EqPreset.HIPHOP -> R.string.preset_hiphop
    EqPreset.ELECTRONIC -> R.string.preset_electronic
    EqPreset.VOCAL -> R.string.preset_vocal
    EqPreset.ACOUSTIC -> R.string.preset_acoustic
    EqPreset.CUSTOM_1 -> R.string.preset_custom_1
    EqPreset.CUSTOM_2 -> R.string.preset_custom_2
}
