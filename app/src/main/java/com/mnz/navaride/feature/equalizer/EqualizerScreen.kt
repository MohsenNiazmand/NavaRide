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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
    var selectedPreset by remember { mutableStateOf(manager.currentPreset) }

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

        when (val cap = manager.capability) {
            is EqualizerCapability.Unsupported -> {
                Text(
                    text = stringResource(R.string.equalizer_unsupported),
                    color = MaterialTheme.colorScheme.error
                )
            }
            is EqualizerCapability.Available -> {
                // Preset chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EqPreset.values().forEach { preset ->
                        FilterChip(
                            selected = selectedPreset == preset,
                            onClick = {
                                selectedPreset = preset
                                manager.applyPreset(preset)
                            },
                            label = {
                                val ctx = androidx.compose.ui.platform.LocalContext.current
                                val resId = ctx.resources.getIdentifier(preset.nameKey, "string", ctx.packageName)
                                Text(if (resId != 0) stringResource(resId) else preset.name)
                            }
                        )
                    }
                }

                // Band sliders
                cap.bands.forEachIndexed { index, band ->
                    var gain by remember { mutableStateOf(0f) }
                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
                        Text(
                            text = stringResource(R.string.equalizer_band_label, band.centerHz),
                            style = MaterialTheme.typography.labelMedium
                        )
                        Slider(
                            value = gain,
                            onValueChange = {
                                gain = it
                                manager.setBandGain(index, it.toInt())
                            },
                            valueRange = band.minMilliBel.toFloat()..band.maxMilliBel.toFloat(),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Button(
                    onClick = {
                        selectedPreset = EqPreset.FLAT
                        manager.applyPreset(EqPreset.FLAT)
                    },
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
