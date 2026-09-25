package com.gymfiik.app.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class AppDestinationsTest {
    @Test
    fun `bottom tabs keep required labels`() {
        assertEquals(listOf("Treinos", "Métricas", "Eu"), AppDestinations.bottomTabs.map { it.label })
    }
}
