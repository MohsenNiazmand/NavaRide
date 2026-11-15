package com.mnz.navaride

import com.mnz.navaride.core.log.AppLogBuffer
import com.mnz.navaride.media.bluetooth.computeBluetoothStatus
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BtLogBufferTest {

    @Test
    fun ringBufferEvictsOldestEntriesAndPersistsToFile() {
        val tempFile = File.createTempFile("navaride_test_logs", ".txt").apply { deleteOnExit() }
        val buffer = AppLogBuffer(maxEntries = 3, logFile = tempFile)

        buffer.append("NavaBT", "I", "first")
        buffer.append("NavaBT", "I", "second")
        buffer.append("NavaBT", "W", "third")
        buffer.append("NavaBT", "E", "fourth")

        val entries = buffer.entries.value
        assertEquals(3, entries.size)
        assertTrue(entries[0].endsWith("second"))
        assertTrue(entries[1].endsWith("third"))
        assertTrue(entries[2].endsWith("fourth"))

        // Reload from file into a new buffer instance
        val reloaded = AppLogBuffer(maxEntries = 3, logFile = tempFile)
        assertEquals(3, reloaded.entries.value.size)
        assertTrue(reloaded.entries.value.last().endsWith("fourth"))

        val formatted = reloaded.formatAll(header = "=== Diag Header ===")
        assertTrue(formatted.contains("=== Diag Header ==="))
        assertTrue(formatted.contains("fourth"))

        reloaded.clear()
        assertTrue(reloaded.entries.value.isEmpty())
    }

    @Test
    fun computeBluetoothStatusPreservesDiagnosticFields() {
        val status = computeBluetoothStatus(
            hasAdapter = true,
            hasPermission = true,
            enabled = true,
            connectedDeviceName = "Pixel 9",
            a2dpSinkSupported = true,
            a2dpSinkConnectionState = 2,
            a2dpSinkStreaming = true,
            avrcpConnected = true,
            hfpClientConnected = false,
            lastCommandResult = "controller.play()"
        )

        assertEquals(2, status.a2dpSinkConnectionState)
        assertTrue(status.a2dpSinkStreaming)
        assertTrue(status.avrcpConnected)
        assertEquals("controller.play()", status.lastCommandResult)
    }
}
