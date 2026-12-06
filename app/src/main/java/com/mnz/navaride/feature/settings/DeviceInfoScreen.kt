package com.mnz.navaride.feature.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BluetoothAudio
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mnz.navaride.R
import com.mnz.navaride.media.bluetooth.BluetoothAudioSourceAdapter
import com.mnz.navaride.vehicle.device.BluetoothAudioTechnology
import com.mnz.navaride.vehicle.device.BluetoothRoutingStrategy
import com.mnz.navaride.vehicle.device.HeadUnitDetector
import com.mnz.navaride.vehicle.device.HeadUnitPlatform
import com.mnz.navaride.vehicle.device.HeadUnitProfile
import kotlinx.coroutines.launch

@Composable
fun DeviceInfoScreen(
    detector: HeadUnitDetector,
    bluetoothAdapter: BluetoothAudioSourceAdapter,
    currentOemPackage: String = "",
    onApplyOemPackage: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var profile by remember { mutableStateOf(detector.getCachedProfile()) }
    var isLoading by remember { mutableStateOf(profile == null) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        if (profile == null) {
            isLoading = true
            profile = detector.detect(forceRefresh = false)
            isLoading = false
        }
    }

    val copiedMsg = stringResource(R.string.device_info_copied)
    val oemAppliedMsg = stringResource(R.string.device_info_oem_applied)

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.settings_device_info_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(R.string.settings_device_info_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            isLoading = true
                            feedbackMessage = null
                            bluetoothAdapter.refreshState()
                            profile = detector.detect(forceRefresh = true)
                            isLoading = false
                        }
                    },
                    enabled = !isLoading
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.device_info_refresh))
                }
                Button(
                    onClick = {
                        val current = profile ?: return@Button
                        val fullReport = buildString {
                            appendLine(current.toReportString())
                            appendLine()
                            appendLine(bluetoothAdapter.dumpDiagnostics())
                        }
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        clipboard?.setPrimaryClip(ClipData.newPlainText("NavaRide Device Report", fullReport))
                        feedbackMessage = copiedMsg
                    },
                    enabled = profile != null
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.device_info_copy_report))
                }
            }
        }

        if (feedbackMessage != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = feedbackMessage!!,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }
        }

        if (isLoading || profile == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            val info = profile!!
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Card 1: Hardware & Platform
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Default.Memory,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(26.dp)
                            )
                            Text(
                                text = stringResource(R.string.device_info_hardware_section),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        HorizontalDivider()
                        InfoRow(
                            label = stringResource(R.string.device_info_platform),
                            value = stringResource(platformLabelRes(info.platform))
                        )
                        InfoRow(
                            label = stringResource(R.string.device_info_manufacturer_model),
                            value = listOf(info.manufacturer, info.model).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { "-" }
                        )
                        InfoRow(
                            label = stringResource(R.string.device_info_board_hardware),
                            value = listOf(info.board, info.hardware, info.device).filter { it.isNotBlank() }.distinct().joinToString(" / ").ifBlank { "-" }
                        )
                        InfoRow(
                            label = stringResource(R.string.device_info_android),
                            value = "Android ${info.androidVersion} (API ${info.sdkInt})"
                        )
                        InfoRow(
                            label = stringResource(R.string.device_info_memory_cpu),
                            value = if (info.totalRamMb > 0L) {
                                val lowRamSuffix = if (info.isLowRamDevice) " (${stringResource(R.string.device_info_low_ram)})" else ""
                                "${info.totalRamMb} MB$lowRamSuffix • ${info.cpuCores} cores"
                            } else {
                                "${info.cpuCores} cores"
                            }
                        )
                    }
                }

                // Card 2: Bluetooth Audio Technology
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Default.BluetoothAudio,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp)
                            )
                            Text(
                                text = stringResource(R.string.device_info_bt_section),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        HorizontalDivider()
                        InfoRow(
                            label = stringResource(R.string.device_info_bt_tech),
                            value = stringResource(btTechLabelRes(info.btTechnology))
                        )
                        InfoRow(
                            label = stringResource(R.string.device_info_bt_strategy),
                            value = stringResource(routingStrategyLabelRes(info.routingStrategy))
                        )
                        InfoRow(
                            label = stringResource(R.string.device_info_bt_profiles),
                            value = "A2DP Sink: ${if (info.a2dpSinkSupported) "Yes" else "No"} • AVRCP: ${if (info.avrcpControllerSupported) "Yes" else "No"}"
                        )
                        InfoRow(
                            label = stringResource(R.string.device_info_oem_packages),
                            value = if (info.detectedOemPackages.isEmpty()) {
                                stringResource(R.string.device_info_none)
                            } else {
                                info.detectedOemPackages.joinToString("\n") { pkg ->
                                    "${pkg.packageName} (${pkg.vendorHint})"
                                }
                            }
                        )

                        Text(
                            text = stringResource(btExplanationRes(info.btTechnology)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        val primaryOem = info.primaryOemPackage
                        if (primaryOem != null && onApplyOemPackage != null && primaryOem != currentOemPackage) {
                            Spacer(Modifier.height(4.dp))
                            FilledTonalButton(
                                onClick = {
                                    onApplyOemPackage(primaryOem)
                                    feedbackMessage = oemAppliedMsg
                                }
                            ) {
                                Text(stringResource(R.string.device_info_use_oem_pkg, primaryOem))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium
        )
    }
}

private fun platformLabelRes(platform: HeadUnitPlatform): Int = when (platform) {
    HeadUnitPlatform.XYAUTO_AC8227L -> R.string.platform_xyauto_ac8227l
    HeadUnitPlatform.FYT_SYU -> R.string.platform_fyt_syu
    HeadUnitPlatform.TOPWAY_TS -> R.string.platform_topway_ts
    HeadUnitPlatform.ALLWINNER -> R.string.platform_allwinner
    HeadUnitPlatform.ROCKCHIP_MTC -> R.string.platform_rockchip_mtc
    HeadUnitPlatform.GOODOCOM_GENERIC -> R.string.platform_goodocom
    HeadUnitPlatform.AOSP_AUTOMOTIVE -> R.string.platform_aosp_automotive
    HeadUnitPlatform.GENERIC_ANDROID -> R.string.platform_generic_android
}

private fun btTechLabelRes(tech: BluetoothAudioTechnology): Int = when (tech) {
    BluetoothAudioTechnology.AOSP_A2DP_SINK -> R.string.bt_tech_aosp_sink
    BluetoothAudioTechnology.OEM_MCU_BLUETOOTH -> R.string.bt_tech_oem_mcu
    BluetoothAudioTechnology.HYBRID_SINK_AND_OEM -> R.string.bt_tech_hybrid
    BluetoothAudioTechnology.SOURCE_ONLY_OR_UNSUPPORTED -> R.string.bt_tech_unsupported
}

private fun routingStrategyLabelRes(strategy: BluetoothRoutingStrategy): Int = when (strategy) {
    BluetoothRoutingStrategy.DIRECT_AOSP_SINK -> R.string.bt_strategy_direct
    BluetoothRoutingStrategy.OEM_HANDOFF_REQUIRED -> R.string.bt_strategy_oem_handoff
    BluetoothRoutingStrategy.UNSUPPORTED -> R.string.bt_strategy_unsupported
}

private fun btExplanationRes(tech: BluetoothAudioTechnology): Int = when (tech) {
    BluetoothAudioTechnology.AOSP_A2DP_SINK -> R.string.bt_tech_explain_aosp
    BluetoothAudioTechnology.OEM_MCU_BLUETOOTH -> R.string.bt_tech_explain_oem
    BluetoothAudioTechnology.HYBRID_SINK_AND_OEM -> R.string.bt_tech_explain_hybrid
    BluetoothAudioTechnology.SOURCE_ONLY_OR_UNSUPPORTED -> R.string.bt_tech_explain_unsupported
}
