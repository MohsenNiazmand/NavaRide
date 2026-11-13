package com.mnz.navaride

import com.mnz.navaride.media.bluetooth.BluetoothReceiverState
import com.mnz.navaride.media.bluetooth.BluetoothStatus
import com.mnz.navaride.media.bluetooth.BluetoothSupportState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BluetoothStatusTest {

    @Test
    fun `default BluetoothStatus has UNSUPPORTED support state`() {
        val status = BluetoothStatus()
        assertEquals(BluetoothSupportState.UNSUPPORTED, status.supportState)
    }

    @Test
    fun `default BluetoothStatus has UNSUPPORTED receiver state`() {
        val status = BluetoothStatus()
        assertEquals(BluetoothReceiverState.UNSUPPORTED, status.receiverState)
    }

    @Test
    fun `default BluetoothStatus has null connected device name`() {
        val status = BluetoothStatus()
        assertNull(status.connectedDeviceName)
    }

    @Test
    fun `READY status with connected device`() {
        val status = BluetoothStatus(
            supportState = BluetoothSupportState.READY,
            receiverState = BluetoothReceiverState.CONNECTED,
            connectedDeviceName = "Car Stereo"
        )
        assertEquals(BluetoothSupportState.READY, status.supportState)
        assertEquals(BluetoothReceiverState.CONNECTED, status.receiverState)
        assertEquals("Car Stereo", status.connectedDeviceName)
    }
}

class ComputeBluetoothStatusTest {
    private fun s(adapter: Boolean, perm: Boolean, on: Boolean, name: String?) =
        com.mnz.navaride.media.bluetooth.computeBluetoothStatus(adapter, perm, on, name)

    @Test fun noAdapterIsUnsupported() =
        assertEquals(BluetoothSupportState.UNSUPPORTED, s(false, true, true, null).supportState)

    @Test fun missingPermissionComesBeforeDisabled() =
        assertEquals(BluetoothSupportState.PERMISSION_REQUIRED, s(true, false, false, null).supportState)

    @Test fun offIsDisabled() =
        assertEquals(BluetoothSupportState.DISABLED, s(true, true, false, null).supportState)

    @Test fun connectedDeviceIsReported() {
        val st = s(true, true, true, "Phone")
        assertEquals(BluetoothReceiverState.CONNECTED, st.receiverState)
        assertEquals("Phone", st.connectedDeviceName)
    }
}

class ComputeBluetoothNamesTest {
    @Test fun connectedNamesDriveTheConnectedState() {
        val st = com.mnz.navaride.media.bluetooth.computeBluetoothStatus(
            true, true, true, null, connectedNames = listOf("Phone", "Watch"), pairedNames = listOf("Phone")
        )
        assertEquals(BluetoothReceiverState.CONNECTED, st.receiverState)
        assertEquals("Phone", st.connectedDeviceName)
        assertEquals(listOf("Phone", "Watch"), st.connectedDeviceNames)
        assertEquals(listOf("Phone"), st.pairedDeviceNames)
    }

    @Test fun noConnectionKeepsPairedList() {
        val st = com.mnz.navaride.media.bluetooth.computeBluetoothStatus(
            true, true, true, null, pairedNames = listOf("Phone")
        )
        assertEquals(BluetoothReceiverState.DISCONNECTED, st.receiverState)
        assertEquals(listOf("Phone"), st.pairedDeviceNames)
    }
}
