package com.mnz.navaride.feature.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mnz.navaride.R
import com.mnz.navaride.app.AppSettings

@Composable
fun AdvancedPlaybackScreen() {
    val context = LocalContext.current
    val appSettings = remember { AppSettings(context) }
    var continuousFolderPlayback by remember { mutableStateOf(appSettings.continuousFolderPlayback) }
    var crossfadeEnabled by remember { mutableStateOf(false) }
    var crossfadeDuration by remember { mutableFloatStateOf(2f) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = stringResource(R.string.advanced_playback_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        // Continuous folder playback toggle
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.continuous_folder_playback_title),
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = stringResource(R.string.continuous_folder_playback_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = continuousFolderPlayback,
                onCheckedChange = {
                    continuousFolderPlayback = it
                    appSettings.continuousFolderPlayback = it
                }
            )
        }

        // Crossfade toggle
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.crossfade_enabled),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge
            )
            Switch(
                checked = crossfadeEnabled,
                onCheckedChange = { crossfadeEnabled = it }
            )
        }

        if (crossfadeEnabled) {
            Text(
                text = stringResource(R.string.crossfade_duration, crossfadeDuration.toInt()),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 4.dp)
            )
            Slider(
                value = crossfadeDuration,
                onValueChange = { crossfadeDuration = it },
                valueRange = 1f..6f,
                steps = 4,
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
            )
        }

        // Gapless section
        Text(
            text = stringResource(R.string.gapless_title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 16.dp, bottom = 4.dp)
        )
        Text(
            text = stringResource(R.string.gapless_description),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // ReplayGain section
        Text(
            text = stringResource(R.string.replaygain_title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 16.dp, bottom = 4.dp)
        )
        Text(
            text = stringResource(R.string.replaygain_description),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // HW note
        Text(
            text = stringResource(R.string.advanced_playback_hw_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.padding(top = 24.dp)
        )
    }
}
