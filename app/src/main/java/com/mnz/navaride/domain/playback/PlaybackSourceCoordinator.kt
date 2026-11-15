package com.mnz.navaride.domain.playback

import kotlinx.coroutines.flow.StateFlow

enum class ActiveAudioSource {
    NONE,
    LOCAL,
    BLUETOOTH
}

interface LocalPlaybackGate {
    val isPlaying: Boolean
    fun pauseForSourceSwitch()
}

interface BluetoothRemoteGate {
    val isRemotePlaying: Boolean
    fun pauseRemote()
    fun playRemote(): Boolean
}

interface PlaybackSourceCoordinator {
    val activeSource: StateFlow<ActiveAudioSource>

    /** R1: Called immediately before any user-initiated local playback starts. */
    fun onUserRequestsLocalPlayback()

    /** R2: Called when user explicitly requests Bluetooth audio playback from the head unit UI. */
    fun onUserRequestsBluetoothPlayback(): Boolean

    /** Toggles Bluetooth playback while arbitrating with local playback. */
    fun onUserTogglesBluetoothPlayback(): Boolean

    /** R3/R4/R7: Called when local player playing state changes. */
    fun onLocalPlayingChanged(isPlaying: Boolean, userInitiated: Boolean)

    /** R3: Called when Bluetooth remote playing state changes (AVRCP or A2DP Sink stream). */
    fun onBluetoothPlayingChanged(isPlaying: Boolean)

    /** R5: Called when all Bluetooth audio devices disconnect. */
    fun onBluetoothDisconnected()

    /** R4: Returns whether non-user auto-resume of local playback is allowed right now. */
    fun canAutoResumeLocal(): Boolean
}
