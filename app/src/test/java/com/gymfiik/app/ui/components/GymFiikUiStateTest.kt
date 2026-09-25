package com.gymfiik.app.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class GymFiikUiStateTest {
    @Test
    fun `empty state keeps action label`() {
        val state = EmptyStateUi(title = "Sem treinos", description = "Crie sua primeira ficha", actionLabel = "Criar ficha")
        assertEquals("Criar ficha", state.actionLabel)
    }
}
