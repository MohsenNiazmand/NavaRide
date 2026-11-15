package com.mnz.navaride

import com.mnz.navaride.domain.playback.ActiveAudioSource
import com.mnz.navaride.domain.playback.BluetoothRemoteGate
import com.mnz.navaride.domain.playback.LocalPlaybackGate
import com.mnz.navaride.playback.coordinator.DefaultPlaybackSourceCoordinator
import com.mnz.navaride.vehicle.keys.VehicleAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyRoutingTest {

    private class FakeLocalGate(
        override var isPlaying: Boolean = false
    ) : LocalPlaybackGate {
        var pauseForSwitchCalls = 0
        var playPauseCalls = 0
        var nextCalls = 0
        var prevCalls = 0

        override fun pauseForSourceSwitch() {
            pauseForSwitchCalls++
            isPlaying = false
        }

        override fun playPause() {
            playPauseCalls++
            isPlaying = !isPlaying
        }

        override fun skipToNext() {
            nextCalls++
        }

        override fun skipToPrevious() {
            prevCalls++
        }
    }

    private class FakeBluetoothGate(
        override var isRemotePlaying: Boolean = false
    ) : BluetoothRemoteGate {
        var pauseRemoteCalls = 0
        var playRemoteCalls = 0
        var nextRemoteCalls = 0
        var prevRemoteCalls = 0

        override fun pauseRemote() {
            pauseRemoteCalls++
            isRemotePlaying = false
        }

        override fun playRemote(): Boolean {
            playRemoteCalls++
            isRemotePlaying = true
            return true
        }

        override fun skipNextRemote() {
            nextRemoteCalls++
        }

        override fun skipPreviousRemote() {
            prevRemoteCalls++
        }
    }

    @Test
    fun `vehicle keys route to local player when activeSource is NONE or LOCAL`() {
        val local = FakeLocalGate()
        val bt = FakeBluetoothGate()
        val coordinator = DefaultPlaybackSourceCoordinator(local, bt)

        // NONE state -> routes to local
        assertTrue(coordinator.dispatchVehicleAction(VehicleAction.PLAY_PAUSE))
        assertEquals(1, local.playPauseCalls)
        assertEquals(0, bt.playRemoteCalls)

        coordinator.onUserRequestsLocalPlayback()
        assertEquals(ActiveAudioSource.LOCAL, coordinator.activeSource.value)

        assertTrue(coordinator.dispatchVehicleAction(VehicleAction.NEXT))
        assertTrue(coordinator.dispatchVehicleAction(VehicleAction.PREVIOUS))
        assertEquals(1, local.nextCalls)
        assertEquals(1, local.prevCalls)
        assertEquals(0, bt.nextRemoteCalls)
        assertEquals(0, bt.prevRemoteCalls)
    }

    @Test
    fun `vehicle keys route to bluetooth remote when activeSource is BLUETOOTH`() {
        val local = FakeLocalGate()
        val bt = FakeBluetoothGate()
        val coordinator = DefaultPlaybackSourceCoordinator(local, bt)

        coordinator.onUserRequestsBluetoothPlayback()
        assertEquals(ActiveAudioSource.BLUETOOTH, coordinator.activeSource.value)
        assertEquals(1, bt.playRemoteCalls)

        assertTrue(coordinator.dispatchVehicleAction(VehicleAction.NEXT))
        assertTrue(coordinator.dispatchVehicleAction(VehicleAction.PREVIOUS))
        assertEquals(1, bt.nextRemoteCalls)
        assertEquals(1, bt.prevRemoteCalls)
        assertEquals(0, local.nextCalls)
        assertEquals(0, local.prevCalls)

        // PLAY_PAUSE while Bluetooth is playing pauses Bluetooth
        assertTrue(coordinator.dispatchVehicleAction(VehicleAction.PLAY_PAUSE))
        assertEquals(1, bt.pauseRemoteCalls)
        assertFalse(bt.isRemotePlaying)
    }

    @Test
    fun `round trip Local to Bluetooth to Local arbitrates both directions cleanly`() {
        var nowMs = 1_000L
        val local = FakeLocalGate()
        val bt = FakeBluetoothGate()
        val coordinator = DefaultPlaybackSourceCoordinator(
            localGate = local,
            bluetoothGate = bt,
            suppressionWindowMs = 600L,
            clockMs = { nowMs }
        )

        // 1. User starts Local playback
        coordinator.onUserRequestsLocalPlayback()
        local.isPlaying = true
        coordinator.onLocalPlayingChanged(isPlaying = true, userInitiated = true)
        assertEquals(ActiveAudioSource.LOCAL, coordinator.activeSource.value)
        assertEquals(0, bt.pauseRemoteCalls)

        // 2. User switches to Bluetooth playback
        nowMs = 3_000L
        coordinator.onUserRequestsBluetoothPlayback()
        assertEquals(ActiveAudioSource.BLUETOOTH, coordinator.activeSource.value)
        assertEquals(1, local.pauseForSwitchCalls)
        assertFalse(local.isPlaying)
        assertEquals(1, bt.playRemoteCalls)
        assertTrue(bt.isRemotePlaying)

        // 3. User goes to Library and selects a local song -> Bluetooth is paused and Local plays
        nowMs = 6_000L
        coordinator.onUserRequestsLocalPlayback()
        local.isPlaying = true
        coordinator.onLocalPlayingChanged(isPlaying = true, userInitiated = true)
        assertEquals(ActiveAudioSource.LOCAL, coordinator.activeSource.value)
        assertEquals(1, bt.pauseRemoteCalls)
        assertFalse(bt.isRemotePlaying)
        assertTrue(local.isPlaying)
    }
}
