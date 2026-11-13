package com.mnz.navaride.feature.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
    var resumeLastTrack by remember { mutableStateOf(prefs.resumeLastTrack) }
    var startupFadeIn by remember { mutableStateOf(prefs.startupFadeIn) }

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
            title = stringResource(R.string.startup_resume_last_track),
            description = stringResource(R.string.startup_resume_last_track_desc),
            checked = resumeLastTrack,
            onCheckedChange = {
                resumeLastTrack = it
                prefs.resumeLastTrack = it
            }
        )

        SettingToggleRow(
            title = stringResource(R.string.startup_fade_in),
            description = stringResource(R.string.startup_fade_in_desc),
            checked = startupFadeIn,
            onCheckedChange = {
                startupFadeIn = it
                prefs.startupFadeIn = it
            }
        )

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
