package com.gymfiik.app.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Test

class GymFiikColorsTest {

    @Test
    fun `resolve returns cyan preset for default argb`() {
        assertEquals(AccentOptions.CYAN, AccentOptions.resolve(0xFF48C7FF.toInt()))
    }

    @Test
    fun `resolve returns violet preset for violet argb`() {
        assertEquals(AccentOptions.VIOLET, AccentOptions.resolve(AccentOptions.VIOLET.argb))
    }

    @Test
    fun `resolve falls back to graphite for unknown argb`() {
        assertEquals(AccentOptions.GRAFITE, AccentOptions.resolve(0xFF123456.toInt()))
    }
}
