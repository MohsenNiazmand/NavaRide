package com.mnz.navaride.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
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
    isLeftHandDrive: Boolean = true,
    onLeftHandDriveChange: (Boolean) -> Unit = {},
    onSleepTimerSelected: (Long?) -> Unit = {},
    swipeTrackEnabled: Boolean = true,
    onSwipeTrackEnabledChange: (Boolean) -> Unit = {},
    twoFingerVolumeEnabled: Boolean = true,
    onTwoFingerVolumeEnabledChange: (Boolean) -> Unit = {},
    twoFingerSeekEnabled: Boolean = true,
    onTwoFingerSeekEnabledChange: (Boolean) -> Unit = {},
    folderSwipeEnabled: Boolean = true,
    onFolderSwipeEnabledChange: (Boolean) -> Unit = {},
    doubleTapPlayPauseEnabled: Boolean = true,
    onDoubleTapPlayPauseEnabledChange: (Boolean) -> Unit = {},
    onReplayGestureGuide: (() -> Unit)? = null
) {
    var selectedSleep by remember { mutableStateOf(SleepOption.OFF) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = stringResource(R.string.driving_ux_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary
        )

        // Home Touch Gestures Section
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.settings_gestures_section_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (onReplayGestureGuide != null) {
                        OutlinedButton(onClick = onReplayGestureGuide) {
                            Text(stringResource(R.string.settings_gestures_replay_guide))
                        }
                    }
                }
                HorizontalDivider()

                GestureToggleRow(
                    title = stringResource(R.string.gesture_guide_swipe_title),
                    subtitle = stringResource(R.string.gesture_guide_swipe_desc),
                    checked = swipeTrackEnabled,
                    onCheckedChange = onSwipeTrackEnabledChange
                )
                GestureToggleRow(
                    title = stringResource(R.string.gesture_guide_folder_title),
                    subtitle = stringResource(R.string.gesture_guide_folder_desc),
                    checked = folderSwipeEnabled,
                    onCheckedChange = onFolderSwipeEnabledChange
                )
                GestureToggleRow(
                    title = stringResource(R.string.gesture_guide_volume_title),
                    subtitle = stringResource(R.string.gesture_guide_volume_desc),
                    checked = twoFingerVolumeEnabled,
                    onCheckedChange = onTwoFingerVolumeEnabledChange
                )
                GestureToggleRow(
                    title = stringResource(R.string.gesture_guide_seek_title),
                    subtitle = stringResource(R.string.gesture_guide_seek_desc),
                    checked = twoFingerSeekEnabled,
                    onCheckedChange = onTwoFingerSeekEnabledChange
                )
                GestureToggleRow(
                    title = stringResource(R.string.gesture_guide_double_tap_title),
                    subtitle = stringResource(R.string.gesture_guide_double_tap_desc),
                    checked = doubleTapPlayPauseEnabled,
                    onCheckedChange = onDoubleTapPlayPauseEnabledChange
                )
            }
        }

        // Driver-side Navigation Rail Position
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.nav_rail_position_title),
                style = MaterialTheme.typography.titleMedium
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(
                    selected = isLeftHandDrive,
                    onClick = { onLeftHandDriveChange(true) },
                    label = { Text(stringResource(R.string.nav_rail_position_left)) }
                )
                FilterChip(
                    selected = !isLeftHandDrive,
                    onClick = { onLeftHandDriveChange(false) },
                    label = { Text(stringResource(R.string.nav_rail_position_right)) }
                )
            }
        }

        // Sleep Timer
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.sleep_timer_title),
                style = MaterialTheme.typography.titleMedium
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SleepOption.entries.forEach { option ->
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
        }

        // Notes
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.anti_burnin_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = stringResource(R.string.speed_volume_unsupported),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = stringResource(R.string.voice_command_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun GestureToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
