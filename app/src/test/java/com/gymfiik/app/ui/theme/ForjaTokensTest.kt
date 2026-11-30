package com.gymfiik.app.ui.theme

import com.gymfiik.app.ui.navigation.AppDestinations
import org.junit.Assert.assertEquals
import org.junit.Test

class ForjaTokensTest {
    @Test
    fun forjaTokensAreExact() {
        assertEquals("#EE6735", ForjaColors.Accent)
        assertEquals("#FAF8FF", ForjaColors.Background)
        assertEquals("#EDEDF9", ForjaColors.SurfaceContainer)
        assertEquals("#1A1B23", ForjaColors.OnSurface)
        assertEquals("#15803D", ForjaColors.Success)
        assertEquals("#BA1A1A", ForjaColors.Error)
        assertEquals(4, AppDestinations.bottomTabs.size)
    }
}
