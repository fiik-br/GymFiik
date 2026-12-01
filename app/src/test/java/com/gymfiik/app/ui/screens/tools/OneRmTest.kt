package com.gymfiik.app.ui.screens.tools

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class OneRmTest {
    @Test
    fun epleyUsesStandardFormula() {
        assertEquals(112.0, oneRmEpley(80.0, 12), 0.01)
    }

    @Test
    fun epleyRejectsInvalidInput() {
        assertThrows(IllegalArgumentException::class.java) { oneRmEpley(0.0, 10) }
        assertThrows(IllegalArgumentException::class.java) { oneRmEpley(80.0, 0) }
        assertThrows(IllegalArgumentException::class.java) { oneRmEpley(80.0, 31) }
    }
}
