package com.gymfiik.app.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class AppDestinationsTest {
    @Test
    fun `bottom tabs keep required label resources`() {
        assertEquals(
            listOf(
                com.gymfiik.app.R.string.nav_workouts,
                com.gymfiik.app.R.string.nav_routines,
                com.gymfiik.app.R.string.nav_progress,
                com.gymfiik.app.R.string.nav_profile,
            ),
            AppDestinations.bottomTabs.map { it.labelRes },
        )
    }
}
