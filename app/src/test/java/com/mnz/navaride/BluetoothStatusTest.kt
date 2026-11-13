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
