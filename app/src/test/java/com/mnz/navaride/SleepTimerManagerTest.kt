package com.mnz.navaride

import com.mnz.navaride.feature.home.SleepTimerManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class SleepTimerManagerTest {

    @Before
    fun setup() {
        SleepTimerManager.clearTimer()
    }

    @Test
    fun `initial state is null`() {
        assertNull(SleepTimerManager.remainingMs.value)
    }

    @Test
    fun `setTimer sets remaining time`() {
        SleepTimerManager.setTimer(60_000L)
        assertEquals(60_000L, SleepTimerManager.remainingMs.value)
    }

    @Test
    fun `tick decrements remaining time`() {
        SleepTimerManager.setTimer(60_000L)
        SleepTimerManager.tick(10_000L)
        assertEquals(50_000L, SleepTimerManager.remainingMs.value)
    }

    @Test
    fun `tick beyond remaining clears timer`() {
        SleepTimerManager.setTimer(5_000L)
        SleepTimerManager.tick(10_000L)
        assertNull(SleepTimerManager.remainingMs.value)
    }

    @Test
    fun `clearTimer sets null`() {
        SleepTimerManager.setTimer(30_000L)
        SleepTimerManager.clearTimer()
        assertNull(SleepTimerManager.remainingMs.value)
    }

    @Test
    fun `tick on null does nothing`() {
        SleepTimerManager.clearTimer()
        SleepTimerManager.tick(5_000L)
        assertNull(SleepTimerManager.remainingMs.value)
    }
}
