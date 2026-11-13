package com.mnz.navaride.feature.bluetooth

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.BluetoothDisabled
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mnz.navaride.R
import com.mnz.navaride.media.bluetooth.BluetoothAudioSourceAdapter
import com.mnz.navaride.media.bluetooth.BluetoothSupportState
import com.mnz.navaride.ui.theme.NavaSuccess
import com.mnz.navaride.ui.theme.NavaWarning

@Composable
fun BluetoothScreen(
    adapter: BluetoothAudioSourceAdapter,
    onRequestPermission: () -> Unit = {},
    onEnableBluetooth: () -> Unit = {},
    onOpenAppSettings: () -> Unit = {}
) {
    val status by adapter.status.collectAsState(initial = null)
    val context = LocalContext.current
    val current = status

    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        if (current == null) {
            Text(stringResource(R.string.state_loading))
            return@Box
        }

        val connectedName = current.connectedDeviceName
        val icon: ImageVector
        val tint: Color
        val message: String
        when (current.supportState) {
            BluetoothSupportState.UNSUPPORTED -> {
                icon = Icons.Default.BluetoothDisabled
                tint = MaterialTheme.colorScheme.onSurfaceVariant
                message = stringResource(R.string.bluetooth_unsupported)
            }
            BluetoothSupportState.DISABLED -> {
                icon = Icons.Default.BluetoothDisabled
                tint = NavaWarning
                message = stringResource(R.string.bluetooth_disabled)
            }
            BluetoothSupportState.PERMISSION_REQUIRED -> {
                icon = Icons.Default.Bluetooth
                tint = NavaWarning
                message = stringResource(R.string.bluetooth_permission_required)
            }
            BluetoothSupportState.READY -> if (connectedName != null) {
                icon = Icons.Default.BluetoothConnected
                tint = NavaSuccess
                message = stringResource(R.string.bluetooth_connected, current.connectedDeviceNames.joinToString())
            } else {
                icon = Icons.Default.Bluetooth
                tint = NavaSuccess
                message = stringResource(R.string.bluetooth_disconnected)
            }
        }

        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.widthIn(max = 560.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 40.dp, vertical = 36.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier.size(112.dp).background(tint.copy(alpha = 0.16f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(60.dp))
                }
                Text(
                    text = stringResource(R.string.bluetooth_source_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.titleMedium,
                    color = tint,
                    textAlign = TextAlign.Center
                )
                if (current.supportState == BluetoothSupportState.READY) {
                    if (current.pairedDeviceNames.isNotEmpty()) {
                        Text(
                            text = stringResource(R.string.bluetooth_paired, current.pairedDeviceNames.joinToString()),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                    Text(
                        text = stringResource(R.string.bluetooth_system_audio_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
                Spacer(Modifier.height(6.dp))
                when (current.supportState) {
                    BluetoothSupportState.PERMISSION_REQUIRED -> {
                        Button(onClick = onRequestPermission, modifier = Modifier.height(56.dp)) {
                            Text(stringResource(R.string.bluetooth_grant_permission), style = MaterialTheme.typography.titleMedium)
                        }
                        OutlinedButton(onClick = onOpenAppSettings, modifier = Modifier.height(52.dp)) {
                            Text(stringResource(R.string.permission_open_settings))
                        }
                    }
                    BluetoothSupportState.DISABLED -> {
                        Button(onClick = onEnableBluetooth, modifier = Modifier.height(56.dp)) {
                            Text(stringResource(R.string.bluetooth_turn_on), style = MaterialTheme.typography.titleMedium)
                        }
                        OutlinedButton(
                            onClick = {
                                context.startActivity(
                                    Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            },
                            modifier = Modifier.height(52.dp)
                        ) {
                            Text(stringResource(R.string.bluetooth_open_settings))
                        }
                    }
                    BluetoothSupportState.READY -> OutlinedButton(
                        onClick = {
                            context.startActivity(
                                Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        },
                        modifier = Modifier.height(52.dp)
                    ) {
                        Text(stringResource(R.string.bluetooth_open_settings))
                    }
                    else -> Unit
                }
            }
        }
    }
}
