package com.mnz.navaride.feature.bluetooth

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mnz.navaride.R
import com.mnz.navaride.media.bluetooth.BluetoothAudioSourceAdapter
import com.mnz.navaride.media.bluetooth.BluetoothSupportState

@Composable
fun BluetoothScreen(
    adapter: BluetoothAudioSourceAdapter,
    onRequestPermission: () -> Unit = {},
    onEnableBluetooth: () -> Unit = {},
    onOpenAppSettings: () -> Unit = {}
) {
    val status by adapter.status.collectAsState(initial = null)
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.bluetooth_source_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary
        )

        val currentStatus = status
        if (currentStatus == null) {
            Text(stringResource(R.string.state_loading))
            return@Column
        }

        when (currentStatus.supportState) {
            BluetoothSupportState.UNSUPPORTED -> {
                Text(
                    text = stringResource(R.string.bluetooth_unsupported),
                    modifier = Modifier.padding(top = 16.dp)
                )
            }
            BluetoothSupportState.DISABLED -> {
                Text(
                    text = stringResource(R.string.bluetooth_disabled),
                    modifier = Modifier.padding(top = 16.dp)
                )
                Button(
                    onClick = onEnableBluetooth,
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    Text(stringResource(R.string.bluetooth_turn_on))
                }
                Button(
                    onClick = {
                        context.startActivity(
                            Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    },
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    Text(stringResource(R.string.bluetooth_open_settings))
                }
            }
            BluetoothSupportState.PERMISSION_REQUIRED -> {
                Text(
                    text = stringResource(R.string.bluetooth_permission_required),
                    modifier = Modifier.padding(top = 16.dp)
                )
                Button(
                    onClick = onRequestPermission,
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    Text(stringResource(R.string.bluetooth_grant_permission))
                }
                Button(
                    onClick = onOpenAppSettings,
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    Text(stringResource(R.string.permission_open_settings))
                }
            }
            BluetoothSupportState.READY -> {
                val deviceName = currentStatus.connectedDeviceName
                val text = if (deviceName != null) {
                    stringResource(R.string.bluetooth_connected, deviceName)
                } else {
                    stringResource(R.string.bluetooth_disconnected)
                }
                Text(
                    text = text,
                    modifier = Modifier.padding(top = 16.dp),
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}
