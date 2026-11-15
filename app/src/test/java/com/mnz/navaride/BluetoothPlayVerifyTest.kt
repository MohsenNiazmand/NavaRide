package com.mnz.navaride

import com.mnz.navaride.media.bluetooth.BluetoothPlayError
import com.mnz.navaride.media.bluetooth.BluetoothPlayVerifier
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BluetoothPlayVerifyTest {

    @Test
    fun `stream starts within 3 seconds clears error without retry`() = runTest {
        var playing = false
        var retryCount = 0
        var lastError: BluetoothPlayError? = null

        val verifier = BluetoothPlayVerifier(
            scope = backgroundScope,
            verifyDelayMs = 3_000L,
            isPlayingProvider = { playing },
            onRetrySendPlay = { retryCount++ },
            onVerifyResult = { lastError = it }
        )

        verifier.onPlayRequested()
        advanceTimeBy(1_500L)
        playing = true
        advanceTimeBy(2_000L)
        runCurrent()

        assertEquals(0, retryCount)
        assertNull(lastError)
    }

    @Test
    fun `stream does not start in first 3 seconds triggers one retry and succeeds if playing starts`() = runTest {
        var playing = false
        var retryCount = 0
        var lastError: BluetoothPlayError? = null

        val verifier = BluetoothPlayVerifier(
            scope = backgroundScope,
            verifyDelayMs = 3_000L,
            isPlayingProvider = { playing },
            onRetrySendPlay = {
                retryCount++
                playing = true
            },
            onVerifyResult = { lastError = it }
        )

        verifier.onPlayRequested()
        advanceTimeBy(3_000L)
        runCurrent()
        assertEquals(1, retryCount)

        advanceTimeBy(3_000L)
        runCurrent()
        assertNull(lastError)
    }

    @Test
    fun `stream still not playing after retry reports NO_STREAM`() = runTest {
        var playing = false
        var retryCount = 0
        var lastError: BluetoothPlayError? = null

        val verifier = BluetoothPlayVerifier(
            scope = backgroundScope,
            verifyDelayMs = 3_000L,
            isPlayingProvider = { playing },
            onRetrySendPlay = { retryCount++ },
            onVerifyResult = { lastError = it }
        )

        verifier.onPlayRequested()
        advanceTimeBy(3_000L)
        runCurrent()
        assertEquals(1, retryCount)
        assertNull(lastError)

        advanceTimeBy(3_000L)
        runCurrent()
        assertEquals(BluetoothPlayError.NO_STREAM, lastError)

        // When stream later confirms, error is cleared
        playing = true
        verifier.onStreamConfirmed()
        assertNull(lastError)
    }
}
