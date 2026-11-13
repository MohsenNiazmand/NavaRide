package com.mnz.navaride.feature.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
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

private enum class SleepOption(val labelRes: Int, val durationMs: Long?) {
    OFF(R.string.sleep_timer_off, null),
    MIN15(R.string.sleep_timer_15min, 15 * 60 * 1000L),
    MIN30(R.string.sleep_timer_30min, 30 * 60 * 1000L),
    MIN60(R.string.sleep_timer_60min, 60 * 60 * 1000L)
}

@Composable
fun DrivingUxScreen(
    onSleepTimerSelected: (Long?) -> Unit = {}
) {
    var drivingMode by remember { mutableStateOf(false) }
    var selectedSleep by remember { mutableStateOf(SleepOption.OFF) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = stringResource(R.string.driving_ux_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        // Driving Mode toggle
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = stringResource(R.string.driving_mode_title), style = MaterialTheme.typography.bodyLarge)
                Text(
                    text = stringResource(R.string.driving_mode_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = drivingMode, onCheckedChange = { drivingMode = it })
        }

        // Sleep Timer
        Text(
            text = stringResource(R.string.sleep_timer_title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
        )
        Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
            SleepOption.values().forEach { option ->
                FilterChip(
                    selected = selectedSleep == option,
                    onClick = {
                        selectedSleep = option
                        onSleepTimerSelected(option.durationMs)
                    },
                    label = { Text(stringResource(option.labelRes)) }
                )
            }
        }

        // Notes
        Text(
            text = stringResource(R.string.anti_burnin_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 24.dp)
        )
        Text(
            text = stringResource(R.string.speed_volume_unsupported),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp)
        )
        Text(
            text = stringResource(R.string.voice_command_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}
