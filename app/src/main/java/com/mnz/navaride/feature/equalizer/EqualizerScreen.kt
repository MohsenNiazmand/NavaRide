package com.mnz.navaride.feature.equalizer

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mnz.navaride.R
import com.mnz.navaride.audio.effects.EqPreset
import com.mnz.navaride.audio.effects.EqualizerCapability
import com.mnz.navaride.audio.effects.EqualizerManager
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EqualizerScreen(manager: EqualizerManager) {
    val capability by manager.capability.collectAsState()
    val levels by manager.bandLevels.collectAsState()
    val selectedPreset by manager.preset.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp, vertical = 20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.equalizer_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            if (capability is EqualizerCapability.Available) {
                Button(onClick = { manager.reset() }, modifier = Modifier.height(52.dp)) {
                    Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.size(8.dp))
                    Text(stringResource(R.string.equalizer_reset), style = MaterialTheme.typography.titleMedium)
                }
            }
        }

        when (val cap = capability) {
            is EqualizerCapability.Unsupported -> {
                Text(
                    text = stringResource(R.string.equalizer_unsupported),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(top = 24.dp)
                )
            }
            is EqualizerCapability.Available -> {
                FlowRow(
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EqPreset.values().forEach { preset ->
                        FilterChip(
                            selected = selectedPreset == preset,
                            onClick = { manager.applyPreset(preset) },
                            modifier = Modifier.height(48.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = Color(0xFF141E2B),
                                selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selectedPreset == preset,
                                borderColor = Color(0xFF3A4B5C),
                                selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                                borderWidth = 1.dp,
                                selectedBorderWidth = 1.dp
                            ),
                            label = {
                                val ctx = LocalContext.current
                                val resId = ctx.resources.getIdentifier(preset.nameKey, "string", ctx.packageName)
                                Text(
                                    if (resId != 0) stringResource(resId) else preset.name,
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                        )
                    }
                }

                val minMb = cap.bands.firstOrNull()?.minMilliBel?.toFloat() ?: -1500f
                val maxMb = cap.bands.firstOrNull()?.maxMilliBel?.toFloat() ?: 1500f
                val active = MaterialTheme.colorScheme.primary
                val track = Color(0xFF2A394A)

                // dB readouts
                Row(modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
                    cap.bands.forEachIndexed { index, _ ->
                        Text(
                            text = stringResource(R.string.equalizer_gain_value, (levels.getOrNull(index) ?: 0) / 100f),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }

                // Sliders with the response curve drawn through the thumbs
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val pad = 14.dp.toPx()
                        val n = cap.bands.size
                        if (n >= 2) {
                            val path = Path()
                            for (i in 0 until n) {
                                val x = size.width * (i + 0.5f) / n
                                val y = yForValue((levels.getOrNull(i) ?: 0).toFloat(), size.height, pad, minMb, maxMb)
                                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                            }
                            drawPath(
                                path,
                                color = active.copy(alpha = 0.55f),
                                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxSize()) {
                        cap.bands.forEachIndexed { index, _ ->
                            Box(
                                modifier = Modifier.weight(1f).fillMaxHeight(),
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
                Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    cap.bands.forEach { band ->
                        Text(
                            text = if (band.centerHz >= 1000) {
                                stringResource(R.string.equalizer_band_label_khz, band.centerHz / 1000)
                            } else {
                                stringResource(R.string.equalizer_band_label, band.centerHz)
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}
