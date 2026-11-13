package com.mnz.navaride

import org.junit.Assert.assertEquals
import org.junit.Test

class PermissionStateTest {

    @Test
    fun `permission state enum values are correct`() {
        val states = PermissionState.entries
        assertEquals(3, states.size)
        assertEquals(PermissionState.GRANTED, PermissionState.valueOf("GRANTED"))
        assertEquals(PermissionState.DENIED, PermissionState.valueOf("DENIED"))
        assertEquals(PermissionState.PERMANENTLY_DENIED, PermissionState.valueOf("PERMANENTLY_DENIED"))
    }
}
