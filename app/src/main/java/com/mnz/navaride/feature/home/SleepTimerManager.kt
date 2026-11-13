package com.mnz.navaride.feature.home

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

object SleepTimerManager {
    private val _remainingMs = MutableStateFlow<Long?>(null)
    val remainingMs: StateFlow<Long?> = _remainingMs

    fun setTimer(durationMs: Long) { _remainingMs.value = durationMs }
    fun clearTimer() { _remainingMs.value = null }
    fun tick(elapsedMs: Long) {
        _remainingMs.value = _remainingMs.value?.let { remaining ->
            val newVal = remaining - elapsedMs
            if (newVal <= 0) null else newVal
        }
    }
}
