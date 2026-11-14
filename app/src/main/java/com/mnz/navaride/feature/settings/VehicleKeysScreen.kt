package com.mnz.navaride.feature.settings

import android.view.KeyEvent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.mnz.navaride.R
import com.mnz.navaride.vehicle.keys.DefaultVehicleInputAdapter
import com.mnz.navaride.vehicle.keys.VehicleAction

private fun formatFriendlyKeyName(keyCode: Int): String {
    return when (keyCode) {
        KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> "Media Play/Pause"
        KeyEvent.KEYCODE_MEDIA_PLAY -> "Media Play"
        KeyEvent.KEYCODE_MEDIA_PAUSE -> "Media Pause"
        KeyEvent.KEYCODE_MEDIA_NEXT -> "Media Next"
        KeyEvent.KEYCODE_MEDIA_PREVIOUS -> "Media Previous"
        KeyEvent.KEYCODE_VOLUME_UP -> "Volume Up"
        KeyEvent.KEYCODE_VOLUME_DOWN -> "Volume Down"
        KeyEvent.KEYCODE_VOLUME_MUTE -> "Volume Mute"
        KeyEvent.KEYCODE_HEADSETHOOK -> "Headset Hook"
        KeyEvent.KEYCODE_MEDIA_STOP -> "Media Stop"
        else -> {
            val raw = KeyEvent.keyCodeToString(keyCode).removePrefix("KEYCODE_").replace('_', ' ')
            if (raw.isNotBlank() && raw != "UNKNOWN") {
                raw.lowercase().split(" ").joinToString(" ") { it.replaceFirstChar(Char::uppercase) }
            } else {
                "Key #$keyCode"
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VehicleKeysScreen(adapter: DefaultVehicleInputAdapter, onReset: () -> Unit) {
    var refresh by remember { mutableIntStateOf(0) }
    val effectiveMappings = remember(refresh) { adapter.getEffectiveMappings() }
    var actionToRemap by remember { mutableStateOf<VehicleAction?>(null) }

    val actionLabels = mapOf(
        VehicleAction.PLAY_PAUSE to stringResource(R.string.vehicle_key_play_pause),
        VehicleAction.NEXT to stringResource(R.string.vehicle_key_next),
        VehicleAction.PREVIOUS to stringResource(R.string.vehicle_key_previous),
        VehicleAction.VOLUME_UP to stringResource(R.string.vehicle_key_vol_up),
        VehicleAction.VOLUME_DOWN to stringResource(R.string.vehicle_key_vol_down)
    )

    // Build action → list of mapped keyCodes
    val actionToKeyCodes: Map<VehicleAction, List<Int>> = effectiveMappings.entries
        .groupBy({ it.value }, { it.key })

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
                val keyCodes = actionToKeyCodes[action].orEmpty()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { actionToRemap = action }
                        .padding(horizontal = 8.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = actionLabels[action] ?: action.name,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    if (keyCodes.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            keyCodes.forEach { keyCode ->
                                Box(
                                    modifier = Modifier
                                        .background(
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                            RoundedCornerShape(10.dp)
                                        )
                                        .border(
                                            1.dp,
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                            RoundedCornerShape(10.dp)
                                        )
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.vehicle_key_bound, formatFriendlyKeyName(keyCode)),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .background(
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    RoundedCornerShape(10.dp)
                                )
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                    RoundedCornerShape(10.dp)
                                )
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.vehicle_key_unbound),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
            }
        }

        Button(
            onClick = {
                onReset()
                refresh++
            },
            modifier = Modifier.padding(top = 16.dp).height(50.dp)
        ) {
            Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.vehicle_key_reset))
        }
    }

    // Remap Modal Dialog
    actionToRemap?.let { targetAction ->
        val focusRequester = remember { FocusRequester() }
        LaunchedEffect(Unit) {
            focusRequester.requestFocus()
        }

        val infiniteTransition = rememberInfiniteTransition(label = "pulse")
        val pulseScale by infiniteTransition.animateFloat(
            initialValue = 0.88f,
            targetValue = 1.18f,
            animationSpec = infiniteRepeatable(
                animation = tween(850, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulseScale"
        )
        val pulseAlpha by infiniteTransition.animateFloat(
            initialValue = 0.20f,
            targetValue = 0.55f,
            animationSpec = infiniteRepeatable(
                animation = tween(850, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulseAlpha"
        )

        Dialog(onDismissRequest = { actionToRemap = null }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .focusRequester(focusRequester)
                    .focusable()
                    .onKeyEvent { keyEvent ->
                        if (keyEvent.nativeKeyEvent.action == KeyEvent.ACTION_DOWN) {
                            val code = keyEvent.nativeKeyEvent.keyCode
                            if (code != KeyEvent.KEYCODE_BACK) {
                                adapter.saveMapping(code, targetAction)
                                actionToRemap = null
                                refresh++
                                return@onKeyEvent true
                            }
                        }
                        false
                    }
            ) {
                Column(
                    modifier = Modifier.padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(96.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(96.dp)
                                .graphicsLayer {
                                    scaleX = pulseScale
                                    scaleY = pulseScale
                                }
                                .background(
                                    MaterialTheme.colorScheme.primary.copy(alpha = pulseAlpha),
                                    CircleShape
                                )
                        )
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.DirectionsCar,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }

                    Text(
                        text = stringResource(
                            R.string.vehicle_key_remap_title,
                            actionLabels[targetAction] ?: targetAction.name
                        ),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Text(
                        text = stringResource(R.string.vehicle_key_press_prompt),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = stringResource(R.string.vehicle_key_press_subtext),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    // Quick-bind presets for testing / emulator units
                    FlowRow(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val quickKeys = listOf(
                            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE to "Play/Pause",
                            KeyEvent.KEYCODE_MEDIA_NEXT to "Next",
                            KeyEvent.KEYCODE_MEDIA_PREVIOUS to "Previous",
                            KeyEvent.KEYCODE_VOLUME_UP to "Vol +",
                            KeyEvent.KEYCODE_VOLUME_DOWN to "Vol -"
                        )
                        quickKeys.forEach { (code, label) ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    adapter.saveMapping(code, targetAction)
                                    actionToRemap = null
                                    refresh++
                                },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                            )
                            Spacer(Modifier.width(6.dp))
                        }
                    }

                    OutlinedButton(
                        onClick = { actionToRemap = null },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text(stringResource(R.string.dialog_cancel))
                    }
                }
            }
        }
    }
}
