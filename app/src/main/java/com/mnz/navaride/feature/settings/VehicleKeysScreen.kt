package com.mnz.navaride.feature.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mnz.navaride.R
import com.mnz.navaride.vehicle.keys.DefaultVehicleInputAdapter
import com.mnz.navaride.vehicle.keys.VehicleAction

@Composable
fun VehicleKeysScreen(adapter: DefaultVehicleInputAdapter, onReset: () -> Unit) {
    var refresh by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val effectiveMappings = androidx.compose.runtime.remember(refresh) { adapter.getEffectiveMappings() }
    val actionLabels = mapOf(
        VehicleAction.PLAY_PAUSE to stringResource(R.string.vehicle_key_play_pause),
        VehicleAction.NEXT to stringResource(R.string.vehicle_key_next),
        VehicleAction.PREVIOUS to stringResource(R.string.vehicle_key_previous),
        VehicleAction.VOLUME_UP to stringResource(R.string.vehicle_key_vol_up),
        VehicleAction.VOLUME_DOWN to stringResource(R.string.vehicle_key_vol_down)
    )

    // Build action → keyName map
    val actionToKeyName: Map<VehicleAction, String> = effectiveMappings.entries
        .groupBy({ it.value }, { android.view.KeyEvent.keyCodeToString(it.key) })
        .mapValues { it.value.joinToString(", ") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = stringResource(R.string.vehicle_keys_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        LazyColumn(modifier = Modifier.weight(1f)) {
            items(VehicleAction.values().filter { it != VehicleAction.NONE }) { action ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = actionLabels[action] ?: action.name,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = actionToKeyName[action] ?: stringResource(R.string.vehicle_key_not_assigned),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                HorizontalDivider()
            }
        }

        Button(
            onClick = {
                onReset()
                refresh++
            },
            modifier = Modifier.padding(top = 16.dp)
        ) {
            Text(stringResource(R.string.vehicle_key_reset))
        }
    }
}
