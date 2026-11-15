package com.mnz.navaride

import com.mnz.navaride.media.scanner.shouldRunIndexer
import com.mnz.navaride.media.scanner.shouldRunScan
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScanThrottleTest {

    private val sixHoursMs = 6 * 3600 * 1000L
    private val twentyFourHoursMs = 24 * 3600 * 1000L

    @Test
    fun `force flag always triggers scan`() {
        val now = 100_000_000L
        assertTrue(
            shouldRunScan(
                now = now,
                lastScanAt = now - 1000L,
                lastGeneration = 42L,
                currentGeneration = 42L,
                force = true
            )
        )
    }

    @Test
    fun `first scan on fresh install always runs`() {
        val now = 100_000_000L
        assertTrue(
            shouldRunScan(
                now = now,
                lastScanAt = 0L,
                lastGeneration = -1L,
                currentGeneration = 10L,
                force = false
            )
        )
    }

    @Test
    fun `generation changed triggers scan even within six hours`() {
        val now = 100_000_000L
        assertTrue(
            shouldRunScan(
                now = now,
                lastScanAt = now - 60_000L, // 1 min ago
                lastGeneration = 10L,
                currentGeneration = 11L,
                force = false
            )
        )
    }

    @Test
    fun `generation unchanged skips scan within six hours`() {
        val now = 100_000_000L
        assertFalse(
            shouldRunScan(
                now = now,
                lastScanAt = now - (2 * 3600 * 1000L), // 2 hours ago
                lastGeneration = 10L,
                currentGeneration = 10L,
                force = false
            )
        )
    }

    @Test
    fun `generation unchanged runs scan after six hours`() {
        val now = 100_000_000L
        assertTrue(
            shouldRunScan(
                now = now,
                lastScanAt = now - sixHoursMs - 1000L,
                lastGeneration = 10L,
                currentGeneration = 10L,
                force = false
            )
        )
    }

    @Test
    fun `legacy API without generation skips scan within six hours`() {
        val now = 100_000_000L
        assertFalse(
            shouldRunScan(
                now = now,
                lastScanAt = now - (3 * 3600 * 1000L),
                lastGeneration = -1L,
                currentGeneration = -1L,
                force = false
            )
        )
    }

    @Test
    fun `legacy API without generation runs scan after six hours`() {
        val now = 100_000_000L
        assertTrue(
            shouldRunScan(
                now = now,
                lastScanAt = now - sixHoursMs - 1000L,
                lastGeneration = -1L,
                currentGeneration = -1L,
                force = false
            )
        )
    }

    @Test
    fun `indexer throttling respects 24 hours interval and force flag`() {
        val now = 100_000_000L

        // Force runs indexer
        assertTrue(shouldRunIndexer(now, lastIndexerAt = now - 1000L, force = true))

        // First indexer run runs
        assertTrue(shouldRunIndexer(now, lastIndexerAt = 0L, force = false))

        // Within 24 hours skips indexer
        assertFalse(shouldRunIndexer(now, lastIndexerAt = now - (12 * 3600 * 1000L), force = false))

        // After 24 hours runs indexer
        assertTrue(shouldRunIndexer(now, lastIndexerAt = now - twentyFourHoursMs - 1000L, force = false))
    }
}
