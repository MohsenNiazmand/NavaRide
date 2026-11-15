package com.mnz.navaride.feature.settings

import androidx.compose.foundation.layout.Arrangement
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
import com.mnz.navaride.app.startup.StartupPreferences

@Composable
fun StartupSettingsScreen(prefs: StartupPreferences) {
    var autoResume by remember { mutableStateOf(prefs.autoResume) }
    var autoResumeOnPower by remember { mutableStateOf(prefs.autoResumeOnPower) }
    var maxDuration by remember { mutableStateOf(prefs.autoResumeMaxDurationMinutes) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = stringResource(R.string.startup_settings_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        SettingToggleRow(
            title = stringResource(R.string.startup_auto_resume),
            description = stringResource(R.string.startup_auto_resume_desc),
            checked = autoResume,
            onCheckedChange = {
                autoResume = it
                prefs.autoResume = it
            }
        )

        SettingToggleRow(
            title = stringResource(R.string.startup_auto_resume_on_power),
            description = stringResource(R.string.startup_auto_resume_on_power_desc),
            checked = autoResumeOnPower,
            onCheckedChange = {
                autoResumeOnPower = it
                prefs.autoResumeOnPower = it
            }
        )

        if (autoResume || autoResumeOnPower) {
            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                val currentLabel = when (maxDuration) {
                    15 -> stringResource(R.string.startup_duration_15min)
                    30 -> stringResource(R.string.startup_duration_30min)
                    60 -> stringResource(R.string.startup_duration_60min)
                    else -> stringResource(R.string.startup_duration_unlimited)
                }
                Text(
                    text = stringResource(R.string.startup_max_power_off_duration, currentLabel),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf(15, 30, 60, 0).forEach { mins ->
                        val label = when (mins) {
                            15 -> stringResource(R.string.startup_duration_15min)
                            30 -> stringResource(R.string.startup_duration_30min)
                            60 -> stringResource(R.string.startup_duration_60min)
                            else -> stringResource(R.string.startup_duration_unlimited)
                        }
                        FilterChip(
                            selected = maxDuration == mins,
                            onClick = {
                                maxDuration = mins
                                prefs.autoResumeMaxDurationMinutes = mins
                            },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }

        Text(
            text = stringResource(R.string.startup_boot_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 24.dp)
        )
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.padding(start = 8.dp)
        )
    }
}
