package com.mnz.navaride

import com.mnz.navaride.domain.playback.ActiveAudioSource
import com.mnz.navaride.domain.playback.BluetoothRemoteGate
import com.mnz.navaride.domain.playback.LocalPlaybackGate
import com.mnz.navaride.playback.coordinator.DefaultPlaybackSourceCoordinator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SourceCoordinatorTest {

    private class FakeLocalGate(
        override var isPlaying: Boolean = false
    ) : LocalPlaybackGate {
        var pauseForSwitchCalls = 0

        override fun pauseForSourceSwitch() {
            pauseForSwitchCalls++
            isPlaying = false
        }
    }

    private class FakeBluetoothGate(
        override var isRemotePlaying: Boolean = false
    ) : BluetoothRemoteGate {
        var pauseRemoteCalls = 0
        var playRemoteCalls = 0

        override fun pauseRemote() {
            pauseRemoteCalls++
            isRemotePlaying = false
        }

        override fun playRemote(): Boolean {
            playRemoteCalls++
            isRemotePlaying = true
            return true
        }
    }

    @Test
    fun `R1 user starts local playback while bluetooth is playing pauses bluetooth and sets activeSource LOCAL`() {
        val local = FakeLocalGate(isPlaying = false)
        val bt = FakeBluetoothGate(isRemotePlaying = true)
        val coordinator = DefaultPlaybackSourceCoordinator(local, bt)
        coordinator.onBluetoothPlayingChanged(true)
        assertEquals(ActiveAudioSource.BLUETOOTH, coordinator.activeSource.value)

        coordinator.onUserRequestsLocalPlayback()
        local.isPlaying = true

        assertEquals(1, bt.pauseRemoteCalls)
        assertTrue(local.isPlaying)
        assertEquals(ActiveAudioSource.LOCAL, coordinator.activeSource.value)
    }

    @Test
    fun `R2 user clicks bluetooth play while local is playing pauses local and calls playRemote`() {
        val local = FakeLocalGate(isPlaying = true)
        val bt = FakeBluetoothGate(isRemotePlaying = false)
        val coordinator = DefaultPlaybackSourceCoordinator(local, bt)
        coordinator.onLocalPlayingChanged(isPlaying = true, userInitiated = true)
        assertEquals(ActiveAudioSource.LOCAL, coordinator.activeSource.value)

        coordinator.onUserRequestsBluetoothPlayback()

        assertEquals(1, local.pauseForSwitchCalls)
        assertEquals(1, bt.playRemoteCalls)
        assertFalse(local.isPlaying)
        assertTrue(bt.isRemotePlaying)
        assertEquals(ActiveAudioSource.BLUETOOTH, coordinator.activeSource.value)
    }

    @Test
    fun `R3 external phone starts bluetooth streaming while local is playing pauses local and switches to BLUETOOTH`() {
        val local = FakeLocalGate(isPlaying = true)
        val bt = FakeBluetoothGate(isRemotePlaying = false)
        val coordinator = DefaultPlaybackSourceCoordinator(local, bt)
        coordinator.onLocalPlayingChanged(isPlaying = true, userInitiated = true)
        assertEquals(ActiveAudioSource.LOCAL, coordinator.activeSource.value)

        // Phone begins streaming
        bt.isRemotePlaying = true
        coordinator.onBluetoothPlayingChanged(true)

        assertEquals(1, local.pauseForSwitchCalls)
        assertFalse(local.isPlaying)
        assertEquals(ActiveAudioSource.BLUETOOTH, coordinator.activeSource.value)
    }

    @Test
    fun `R4 startup auto-resume is blocked when bluetooth is already streaming`() {
        val local = FakeLocalGate(isPlaying = false)
        val bt = FakeBluetoothGate(isRemotePlaying = true)
        val coordinator = DefaultPlaybackSourceCoordinator(local, bt)

        assertFalse(coordinator.canAutoResumeLocal())
    }

    @Test
    fun `R5 bluetooth disconnects while BLUETOOTH is active resets activeSource to NONE without auto-starting local`() {
        val local = FakeLocalGate(isPlaying = false)
        val bt = FakeBluetoothGate(isRemotePlaying = true)
        val coordinator = DefaultPlaybackSourceCoordinator(local, bt)
        coordinator.onBluetoothPlayingChanged(true)
        assertEquals(ActiveAudioSource.BLUETOOTH, coordinator.activeSource.value)

        bt.isRemotePlaying = false
        coordinator.onBluetoothDisconnected()

        assertEquals(ActiveAudioSource.NONE, coordinator.activeSource.value)
        assertFalse(local.isPlaying)
    }

    @Test
    fun `R4 and R7 non-user local auto-resume after focus return is blocked when bluetooth is active`() {
        var nowMs = 5_000L
        val local = FakeLocalGate(isPlaying = false)
        val bt = FakeBluetoothGate(isRemotePlaying = true)
        val coordinator = DefaultPlaybackSourceCoordinator(
            localGate = local,
            bluetoothGate = bt,
            suppressionWindowMs = 600L,
            clockMs = { nowMs }
        )
        coordinator.onBluetoothPlayingChanged(true)
        assertEquals(ActiveAudioSource.BLUETOOTH, coordinator.activeSource.value)

        // Suppose phone pauses, and 2 seconds later ExoPlayer tries to auto-resume on focus return (userInitiated=false)
        nowMs = 7_000L
        bt.isRemotePlaying = false
        coordinator.onBluetoothPlayingChanged(false)
        assertEquals(ActiveAudioSource.BLUETOOTH, coordinator.activeSource.value)

        local.isPlaying = true
        coordinator.onLocalPlayingChanged(isPlaying = true, userInitiated = false)

        // Must be immediately paused and source remains BLUETOOTH
        assertEquals(1, local.pauseForSwitchCalls)
        assertFalse(local.isPlaying)
        assertEquals(ActiveAudioSource.BLUETOOTH, coordinator.activeSource.value)
    }

    @Test
    fun `R8 anti-ping-pong suppresses delayed bluetooth playing=true callback within suppression window of switching to LOCAL`() {
        var nowMs = 10_000L
        val local = FakeLocalGate(isPlaying = false)
        val bt = FakeBluetoothGate(isRemotePlaying = true)
        val coordinator = DefaultPlaybackSourceCoordinator(
            localGate = local,
            bluetoothGate = bt,
            suppressionWindowMs = 600L,
            clockMs = { nowMs }
        )
        coordinator.onBluetoothPlayingChanged(true)

        // User switches to local at t=10_000
        coordinator.onUserRequestsLocalPlayback()
        local.isPlaying = true
        assertEquals(ActiveAudioSource.LOCAL, coordinator.activeSource.value)
        assertEquals(1, bt.pauseRemoteCalls)

        // 250ms later, a stale AVRCP/A2DP broadcast arrives claiming playing=true
        nowMs = 10_250L
        coordinator.onBluetoothPlayingChanged(true)

        // Local must NOT be paused
        assertEquals(0, local.pauseForSwitchCalls)
        assertTrue(local.isPlaying)
        assertEquals(ActiveAudioSource.LOCAL, coordinator.activeSource.value)

        // After 700ms (outside 600ms window), genuine external phone play pauses local
        nowMs = 10_700L
        coordinator.onBluetoothPlayingChanged(true)
        assertEquals(1, local.pauseForSwitchCalls)
        assertEquals(ActiveAudioSource.BLUETOOTH, coordinator.activeSource.value)
    }
}
