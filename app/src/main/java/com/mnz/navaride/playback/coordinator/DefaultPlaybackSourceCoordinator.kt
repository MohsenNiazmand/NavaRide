package com.mnz.navaride.playback.coordinator

import com.mnz.navaride.core.log.BtLog
import com.mnz.navaride.domain.playback.ActiveAudioSource
import com.mnz.navaride.domain.playback.BluetoothRemoteGate
import com.mnz.navaride.domain.playback.LocalPlaybackGate
import com.mnz.navaride.domain.playback.PlaybackSourceCoordinator
import com.mnz.navaride.media.bluetooth.OemAudioSourceSwitcher
import com.mnz.navaride.vehicle.keys.VehicleAction
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class DefaultPlaybackSourceCoordinator(
    private val localGate: LocalPlaybackGate,
    private val bluetoothGate: BluetoothRemoteGate,
    private val oemSwitcher: OemAudioSourceSwitcher? = null,
    private val suppressionWindowMs: Long = 1500L,
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) : PlaybackSourceCoordinator {

    private val _activeSource = MutableStateFlow(ActiveAudioSource.NONE)
    override val activeSource: StateFlow<ActiveAudioSource> = _activeSource.asStateFlow()

    @Volatile
    private var suppressBtEventsUntilMs: Long = 0L

    @Volatile
    private var suppressLocalEventsUntilMs: Long = 0L

    override fun onUserRequestsLocalPlayback() {
        val now = clockMs()
        val wasBtActive = _activeSource.value == ActiveAudioSource.BLUETOOTH || bluetoothGate.isRemotePlaying
        _activeSource.value = ActiveAudioSource.LOCAL
        if (wasBtActive) {
            suppressBtEventsUntilMs = now + suppressionWindowMs
            BtLog.audio("Coordinator[R1]: User requested LOCAL playback while BLUETOOTH active -> pausing Bluetooth remote")
            bluetoothGate.pauseRemote()
            oemSwitcher?.switchToLocalSource()
        } else {
            BtLog.audio("Coordinator[R1]: User requested LOCAL playback -> activeSource=LOCAL")
        }
    }

    override fun onUserRequestsBluetoothPlayback(): Boolean {
        val now = clockMs()
        suppressLocalEventsUntilMs = now + suppressionWindowMs
        if (localGate.isPlaying || _activeSource.value == ActiveAudioSource.LOCAL) {
            BtLog.audio("Coordinator[R2]: User requested BLUETOOTH playback -> pausing local player")
            localGate.pauseForSourceSwitch()
        }
        _activeSource.value = ActiveAudioSource.BLUETOOTH
        val sent = bluetoothGate.playRemote()
        BtLog.audio("Coordinator[R2]: Sent Bluetooth playRemote() -> sent=$sent, activeSource=BLUETOOTH")
        return sent
    }

    override fun onUserTogglesBluetoothPlayback(): Boolean {
        return if (bluetoothGate.isRemotePlaying) {
            val now = clockMs()
            suppressBtEventsUntilMs = now + suppressionWindowMs
            BtLog.audio("Coordinator: User paused BLUETOOTH playback")
            bluetoothGate.pauseRemote()
            false
        } else {
            onUserRequestsBluetoothPlayback()
        }
    }

    override fun onLocalPlayingChanged(isPlaying: Boolean, userInitiated: Boolean) {
        val now = clockMs()
        if (now < suppressLocalEventsUntilMs) {
            BtLog.audio("Coordinator[R8]: Ignoring suppressed local playing change (isPlaying=$isPlaying)")
            return
        }
        if (isPlaying) {
            if (!userInitiated && (_activeSource.value == ActiveAudioSource.BLUETOOTH || bluetoothGate.isRemotePlaying)) {
                // R4 / R7: Non-user local playback started while Bluetooth is active -> block it!
                suppressLocalEventsUntilMs = now + suppressionWindowMs
                BtLog.audio("Coordinator[R4/R7]: Blocking non-user local auto-resume while BLUETOOTH is active")
                localGate.pauseForSourceSwitch()
                return
            }
            if (_activeSource.value == ActiveAudioSource.BLUETOOTH || bluetoothGate.isRemotePlaying) {
                suppressBtEventsUntilMs = now + suppressionWindowMs
                BtLog.audio("Coordinator[R1]: Local started playing -> pausing Bluetooth remote")
                bluetoothGate.pauseRemote()
            }
            _activeSource.value = ActiveAudioSource.LOCAL
        }
    }

    override fun onBluetoothPlayingChanged(isPlaying: Boolean) {
        val now = clockMs()
        if (now < suppressBtEventsUntilMs) {
            BtLog.audio("Coordinator[R8]: Ignoring suppressed Bluetooth playing change (isPlaying=$isPlaying)")
            return
        }
        if (isPlaying) {
            // R3: Phone started playing externally -> pause local playback immediately
            if (localGate.isPlaying || _activeSource.value == ActiveAudioSource.LOCAL) {
                suppressLocalEventsUntilMs = now + suppressionWindowMs
                BtLog.audio("Coordinator[R3]: Phone started Bluetooth playback -> pausing local player")
                localGate.pauseForSourceSwitch()
            }
            _activeSource.value = ActiveAudioSource.BLUETOOTH
        }
    }

    override fun onBluetoothDisconnected() {
        if (_activeSource.value == ActiveAudioSource.BLUETOOTH) {
            BtLog.audio("Coordinator[R5]: Bluetooth disconnected while active -> activeSource=NONE (no local auto-resume)")
            _activeSource.value = ActiveAudioSource.NONE
        }
    }

    override fun canAutoResumeLocal(): Boolean {
        val allowed = _activeSource.value != ActiveAudioSource.BLUETOOTH && !bluetoothGate.isRemotePlaying
        if (!allowed) {
            BtLog.audio("Coordinator[R4]: Denied local auto-resume because Bluetooth is active/playing")
        }
        return allowed
    }

    override fun dispatchVehicleAction(action: VehicleAction): Boolean {
        val source = _activeSource.value
        BtLog.audio("Coordinator[R6]: dispatchVehicleAction action=$action activeSource=$source")
        return when (source) {
            ActiveAudioSource.BLUETOOTH -> when (action) {
                VehicleAction.PLAY_PAUSE -> {
                    onUserTogglesBluetoothPlayback()
                    true
                }
                VehicleAction.NEXT -> {
                    bluetoothGate.skipNextRemote()
                    true
                }
                VehicleAction.PREVIOUS -> {
                    bluetoothGate.skipPreviousRemote()
                    true
                }
                else -> false
            }
            ActiveAudioSource.LOCAL, ActiveAudioSource.NONE -> when (action) {
                VehicleAction.PLAY_PAUSE -> {
                    localGate.playPause()
                    true
                }
                VehicleAction.NEXT -> {
                    localGate.skipToNext()
                    true
                }
                VehicleAction.PREVIOUS -> {
                    localGate.skipToPrevious()
                    true
                }
                else -> false
            }
        }
    }
}
