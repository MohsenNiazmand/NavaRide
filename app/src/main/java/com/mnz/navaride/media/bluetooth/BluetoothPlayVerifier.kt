package com.mnz.navaride.media.bluetooth

import com.mnz.navaride.core.log.BtLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Verifies that an explicit Bluetooth Play command actually results in remote streaming
 * (`isPlayingProvider() == true`) within [verifyDelayMs].
 * If not playing after [verifyDelayMs], retries once via [onRetrySendPlay], waits another
 * [verifyDelayMs], and if still not playing reports [BluetoothPlayError.NO_STREAM].
 */
class BluetoothPlayVerifier(
    private val scope: CoroutineScope,
    private val verifyDelayMs: Long = 3_000L,
    private val isPlayingProvider: () -> Boolean,
    private val onRetrySendPlay: () -> Unit,
    private val onVerifyResult: (BluetoothPlayError?) -> Unit
) {
    private var verifyJob: Job? = null

    fun onPlayRequested() {
        verifyJob?.cancel()
        onVerifyResult(null)
        verifyJob = scope.launch {
            delay(verifyDelayMs)
            if (isPlayingProvider()) {
                onVerifyResult(null)
                return@launch
            }
            BtLog.w("BluetoothPlayVerifier: No stream detected after ${verifyDelayMs}ms, retrying play command once")
            onRetrySendPlay()
            delay(verifyDelayMs)
            if (isPlayingProvider()) {
                onVerifyResult(null)
            } else {
                BtLog.w("BluetoothPlayVerifier: Still no stream after retry -> reporting NO_STREAM")
                onVerifyResult(BluetoothPlayError.NO_STREAM)
            }
        }
    }

    fun onStreamConfirmed() {
        verifyJob?.cancel()
        verifyJob = null
        onVerifyResult(null)
    }

    fun cancel() {
        verifyJob?.cancel()
        verifyJob = null
    }
}
