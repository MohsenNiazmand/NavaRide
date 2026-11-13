package com.mnz.navaride

import com.mnz.navaride.core.result.AppException
import com.mnz.navaride.core.result.AppResult
import com.mnz.navaride.core.result.map
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppResultTest {
    @Test
    fun `success result holds data`() {
        val result: AppResult<Int> = AppResult.Success(42)
        assertTrue(result is AppResult.Success)
        assertEquals(42, (result as AppResult.Success).data)
    }

    @Test
    fun `error result holds exception`() {
        val ex = AppException.FileNotFound("test.mp3")
        val result: AppResult<Int> = AppResult.Error(ex)
        assertTrue(result is AppResult.Error)
        assertEquals(ex, (result as AppResult.Error).exception)
    }

    @Test
    fun `map transforms success`() {
        val result = AppResult.Success(10).map { it * 2 }
        assertEquals(AppResult.Success(20), result)
    }
}
