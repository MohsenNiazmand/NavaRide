package com.mnz.navaride.feature.equalizer

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import kotlin.math.roundToInt
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mnz.navaride.R
import com.mnz.navaride.audio.effects.EqPreset
import com.mnz.navaride.audio.effects.EqualizerCapability
import com.mnz.navaride.audio.effects.EqualizerManager

@Composable
fun EqualizerScreen(manager: EqualizerManager) {
    val capability by manager.capability.collectAsState()
    val levels by manager.bandLevels.collectAsState()
    val selectedPreset by manager.preset.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = stringResource(R.string.equalizer_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        when (val cap = capability) {
            is EqualizerCapability.Unsupported -> {
                Text(
                    text = stringResource(R.string.equalizer_unsupported),
                    color = MaterialTheme.colorScheme.error
                )
            }
            is EqualizerCapability.Available -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EqPreset.values().forEach { preset ->
                        FilterChip(
                            selected = selectedPreset == preset,
                            onClick = { manager.applyPreset(preset) },
                            label = {
                                val ctx = androidx.compose.ui.platform.LocalContext.current
                                val resId = ctx.resources.getIdentifier(preset.nameKey, "string", ctx.packageName)
                                Text(if (resId != 0) stringResource(resId) else preset.name)
                            }
                        )
                    }
                }

                cap.bands.forEachIndexed { index, band ->
                    val level = levels.getOrNull(index) ?: 0
                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.equalizer_band_label, band.centerHz),
                                style = MaterialTheme.typography.labelMedium
                            )
                            Text(
                                text = stringResource(R.string.equalizer_gain_db, level / 100f),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        Slider(
                            value = level.toFloat(),
                            onValueChange = { manager.setBandGain(index, it.roundToInt()) },
                            valueRange = band.minMilliBel.toFloat()..band.maxMilliBel.toFloat(),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Button(
                    onClick = { manager.reset() },
                    modifier = Modifier
                        .align(Alignment.End)
                        .padding(top = 8.dp)
                ) {
                    Text(stringResource(R.string.equalizer_reset))
                }
            }
        }
    }
}
