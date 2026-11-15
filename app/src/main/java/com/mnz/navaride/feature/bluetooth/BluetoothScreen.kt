package com.mnz.navaride.feature.bluetooth

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.BluetoothSearching
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothAudio
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.BluetoothDisabled
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mnz.navaride.R
import com.mnz.navaride.media.bluetooth.BluetoothAudioSourceAdapter
import com.mnz.navaride.media.bluetooth.BluetoothDeviceItem
import com.mnz.navaride.media.bluetooth.BluetoothPlayError
import com.mnz.navaride.media.bluetooth.BluetoothStatus
import com.mnz.navaride.media.bluetooth.BluetoothSupportState
import com.mnz.navaride.ui.theme.NavaSuccess
import com.mnz.navaride.ui.theme.NavaWarning

@Composable
fun BluetoothScreen(
    adapter: BluetoothAudioSourceAdapter,
    onRequestPermission: () -> Unit = {},
    onEnableBluetooth: () -> Unit = {},
    onMakeDiscoverable: () -> Unit = {},
    onStartScan: () -> Unit = { adapter.startScan() },
    onStopScan: () -> Unit = { adapter.stopScan() },
    onPauseLocalPlayback: () -> Unit = {},
    onToggleBluetoothPlayback: () -> Unit = {
        onPauseLocalPlayback()
        adapter.playPauseRemote()
    },
    onActivateBluetoothAudio: () -> Unit = {
        onPauseLocalPlayback()
        adapter.activateBluetoothAudio()
    },
    onOpenAppSettings: () -> Unit = {},
    oemPackage: String = "",
    onOemPackageSave: ((String) -> Unit)? = null
) {
    val status by adapter.status.collectAsState(initial = null)
    val context = LocalContext.current
    val current = status

    if (current == null) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.state_loading))
        }
        return
    }

    if (current.supportState != BluetoothSupportState.READY) {
        BluetoothNotReadyCard(
            current = current,
            onRequestPermission = onRequestPermission,
            onEnableBluetooth = onEnableBluetooth,
            onOpenAppSettings = onOpenAppSettings,
            onOpenCarBt = { adapter.openOemBluetoothApp() },
            onOpenSystemBtSettings = {
                try {
                    context.startActivity(
                        Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                } catch (_: Throwable) {}
            }
        )
        return
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Left column: Host status + Phone Bluetooth Audio Receiver & AVRCP Remote Controls
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    val isConnected = current.connectedDeviceName != null
                    val badgeColor = if (isConnected) NavaSuccess else MaterialTheme.colorScheme.primary
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .background(badgeColor.copy(alpha = 0.16f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isConnected) Icons.Default.BluetoothConnected else Icons.Default.Bluetooth,
                                contentDescription = null,
                                tint = badgeColor,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.bluetooth_source_title),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isConnected) {
                                    stringResource(R.string.bluetooth_connected, current.connectedDeviceNames.joinToString())
                                } else {
                                    stringResource(R.string.bluetooth_disconnected)
                                },
                                style = MaterialTheme.typography.bodyLarge,
                                color = badgeColor
                            )
                            if (current.hostDeviceName.isNotBlank()) {
                                Text(
                                    text = stringResource(R.string.bluetooth_host_name, current.hostDeviceName),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (current.isDiscoverable) {
                                Text(
                                    text = stringResource(R.string.bluetooth_discoverable_active),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    // Phone Bluetooth Audio Card (Now Playing & Remote Control over AVRCP/A2DP Sink)
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Default.BluetoothAudio,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = stringResource(R.string.bluetooth_player_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            val meta = current.mediaMetadata
                            if (meta.title.isNotBlank()) {
                                Text(
                                    text = meta.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                                if (meta.artist.isNotBlank()) {
                                    Text(
                                        text = meta.artist,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            } else {
                                Text(
                                    text = stringResource(R.string.bluetooth_player_no_track),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(20.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                FilledIconButton(
                                    onClick = {
                                        onPauseLocalPlayback()
                                        adapter.skipPreviousRemote()
                                    },
                                    modifier = Modifier.size(56.dp),
                                    colors = IconButtonDefaults.filledIconButtonColors(
                                        containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                                    )
                                ) {
                                    Icon(
                                        Icons.Default.SkipPrevious,
                                        contentDescription = stringResource(R.string.action_previous),
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                                FilledIconButton(
                                    onClick = onToggleBluetoothPlayback,
                                    modifier = Modifier.size(68.dp),
                                    colors = IconButtonDefaults.filledIconButtonColors(
                                        containerColor = MaterialTheme.colorScheme.primary
                                    )
                                ) {
                                    Icon(
                                        imageVector = if (meta.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = stringResource(R.string.action_play_pause),
                                        modifier = Modifier.size(36.dp)
                                    )
                                }
                                FilledIconButton(
                                    onClick = {
                                        onPauseLocalPlayback()
                                        adapter.skipNextRemote()
                                    },
                                    modifier = Modifier.size(56.dp),
                                    colors = IconButtonDefaults.filledIconButtonColors(
                                        containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                                    )
                                ) {
                                    Icon(
                                        Icons.Default.SkipNext,
                                        contentDescription = stringResource(R.string.action_next),
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }

                            FilledTonalButton(
                                onClick = onActivateBluetoothAudio,
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Default.BluetoothAudio, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.bluetooth_activate_audio))
                            }

                            val sinkLabel = if (current.a2dpSinkConnectionState == 2 || current.a2dpSinkSupported) {
                                stringResource(R.string.bluetooth_device_connected)
                            } else {
                                stringResource(R.string.bluetooth_diag_Idle)
                            }
                            val streamLabel = if (current.a2dpSinkStreaming) {
                                stringResource(R.string.bluetooth_diag_Streaming)
                            } else {
                                stringResource(R.string.bluetooth_diag_Idle)
                            }
                            val avrcpLabel = if (current.avrcpConnected) {
                                stringResource(R.string.bluetooth_device_connected)
                            } else {
                                stringResource(R.string.bluetooth_diag_Idle)
                            }
                            Text(
                                text = stringResource(R.string.bluetooth_diag_summary, sinkLabel, streamLabel, avrcpLabel),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            when (current.errorHint) {
                                BluetoothPlayError.NO_STREAM -> {
                                    Text(
                                        text = stringResource(R.string.bluetooth_error_no_stream),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = NavaWarning,
                                        textAlign = TextAlign.Center
                                    )
                                }
                                BluetoothPlayError.PRIVILEGED_CONNECT_REJECTED -> {
                                    Text(
                                        text = stringResource(R.string.bluetooth_connect_from_phone_hint),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = NavaWarning,
                                        textAlign = TextAlign.Center
                                    )
                                }
                                null -> Unit
                            }
                        }
                    }

                    Text(
                        text = stringResource(R.string.bluetooth_system_audio_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Bottom action buttons: Make Discoverable + System/Car BT Settings
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(top = 12.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = onMakeDiscoverable,
                            modifier = Modifier.weight(1f).height(52.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                stringResource(R.string.bluetooth_make_visible),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                try {
                                    context.startActivity(
                                        Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                } catch (_: Throwable) {}
                            },
                            modifier = Modifier.weight(1f).height(52.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                stringResource(R.string.bluetooth_system_bt),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (onOemPackageSave != null) {
                        var pkgText by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(oemPackage) }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            androidx.compose.material3.OutlinedTextField(
                                value = pkgText,
                                onValueChange = { pkgText = it },
                                singleLine = true,
                                label = { Text(stringResource(R.string.source_switch_oem_custom_pkg_label)) },
                                placeholder = { Text(stringResource(R.string.source_switch_oem_custom_pkg_hint)) },
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(onClick = { onOemPackageSave(pkgText) }) {
                                Text(stringResource(R.string.source_switch_oem_apply))
                            }
                        }
                    }
                    if (current.hasOemBluetoothApp) {
                        if (!current.a2dpSinkSupported) {
                            Text(
                                text = stringResource(R.string.source_switch_oem_required),
                                style = MaterialTheme.typography.labelMedium,
                                color = NavaWarning
                            )
                        }
                        OutlinedButton(
                            onClick = { adapter.openOemBluetoothApp() },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text(stringResource(R.string.bluetooth_open_car_bt))
                        }
                    }
                }
            }
        }

        // Right column: Device list (Paired & Connected + Nearby Discovery Scan)
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier
                .weight(1.1f)
                .fillMaxHeight()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.bluetooth_paired_section),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (current.isDiscovering) onStopScan() else onStartScan()
                        },
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.BluetoothSearching,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            stringResource(
                                if (current.isDiscovering) R.string.bluetooth_scan_stop else R.string.bluetooth_scan_start
                            )
                        )
                    }
                }

                if (current.isDiscovering) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.bluetooth_scanning),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }

                Spacer(Modifier.height(12.dp))

                if (current.pairedDevices.isEmpty() && current.availableDevices.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.bluetooth_no_devices),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(current.pairedDevices, key = { "paired_${it.address}" }) { device ->
                            BluetoothDeviceRow(
                                device = device,
                                onActionClick = {
                                    if (device.isConnected) {
                                        adapter.disconnectDevice(device.address)
                                    } else {
                                        adapter.connectOrPairDevice(device.address)
                                    }
                                }
                            )
                        }

                        if (current.availableDevices.isNotEmpty()) {
                            item(key = "header_available") {
                                Text(
                                    text = stringResource(R.string.bluetooth_available_section),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
                                )
                            }
                            items(current.availableDevices, key = { "avail_${it.address}" }) { device ->
                                BluetoothDeviceRow(
                                    device = device,
                                    onActionClick = { adapter.connectOrPairDevice(device.address) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BluetoothDeviceRow(
    device: BluetoothDeviceItem,
    onActionClick: () -> Unit
) {
    val statusColor = when {
        device.isConnected -> NavaSuccess
        device.isPaired -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.primary
    }
    val statusLabel = when {
        device.isConnected -> stringResource(R.string.bluetooth_device_connected)
        device.isPaired -> stringResource(R.string.bluetooth_device_paired)
        else -> stringResource(R.string.bluetooth_device_available)
    }
    val actionLabel = when {
        device.isConnected -> stringResource(R.string.bluetooth_action_disconnect)
        device.isPaired -> stringResource(R.string.bluetooth_action_connect)
        else -> stringResource(R.string.bluetooth_action_pair)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (device.isConnected) {
            NavaSuccess.copy(alpha = 0.12f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        },
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onActionClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(statusColor.copy(alpha = 0.18f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (device.isConnected) Icons.Default.BluetoothConnected else Icons.Default.Smartphone,
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(26.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = device.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (device.isConnected) FontWeight.Bold else FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$statusLabel • ${device.address}",
                    style = MaterialTheme.typography.bodySmall,
                    color = statusColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            FilledTonalButton(
                onClick = onActionClick,
                modifier = Modifier.height(48.dp)
            ) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
private fun BluetoothNotReadyCard(
    current: BluetoothStatus,
    onRequestPermission: () -> Unit,
    onEnableBluetooth: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenCarBt: () -> Unit,
    onOpenSystemBtSettings: () -> Unit
) {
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
        BluetoothSupportState.READY -> return
    }

    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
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
                            onClick = onOpenSystemBtSettings,
                            modifier = Modifier.height(52.dp)
                        ) {
                            Text(stringResource(R.string.bluetooth_open_settings))
                        }
                    }
                    else -> Unit
                }
                if (current.hasOemBluetoothApp) {
                    OutlinedButton(onClick = onOpenCarBt, modifier = Modifier.height(48.dp)) {
                        Text(stringResource(R.string.bluetooth_open_car_bt))
                    }
                }
            }
        }
    }
}
