package com.mnz.navaride

import com.mnz.navaride.feature.equalizer.valueFromTouch
import com.mnz.navaride.feature.equalizer.yForValue
import org.junit.Assert.assertEquals
import org.junit.Test

class VerticalSliderMathTest {
    @Test fun topTouchIsMaximumAndBottomIsMinimum() {
        assertEquals(1500f, valueFromTouch(0f, 400f, 20f, -1500f, 1500f), 0.01f)
        assertEquals(-1500f, valueFromTouch(400f, 400f, 20f, -1500f, 1500f), 0.01f)
    }

    @Test fun middleTouchIsZero() =
        assertEquals(0f, valueFromTouch(200f, 400f, 20f, -1500f, 1500f), 0.01f)

    @Test fun valueAndPositionAreInverse() {
        val y = yForValue(600f, 400f, 20f, -1500f, 1500f)
        assertEquals(600f, valueFromTouch(y, 400f, 20f, -1500f, 1500f), 0.5f)
    }
}
