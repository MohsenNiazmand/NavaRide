package com.mnz.navaride

import com.mnz.navaride.ui.navigation.shouldExit
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackPressTest {
    @Test fun firstPressDoesNotExit() = assertFalse(shouldExit(0L, 10_000L))
    @Test fun secondPressInsideWindowExits() = assertTrue(shouldExit(10_000L, 11_500L))
    @Test fun secondPressAfterWindowDoesNotExit() = assertFalse(shouldExit(10_000L, 12_500L))
}
