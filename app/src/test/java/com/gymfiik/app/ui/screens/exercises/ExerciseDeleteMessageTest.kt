package com.gymfiik.app.ui.screens.exercises

import com.gymfiik.app.repository.DeleteOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExerciseDeleteMessageTest {
    @Test
    fun physicalDeletionAndDeactivationHaveDifferentFeedback() {
        assertEquals("Exercício personalizado excluído.", deleteOutcomeMessage(DeleteOutcome.DELETED))
        assertEquals(
            "O exercício já foi usado em treinos e foi desativado.",
            deleteOutcomeMessage(DeleteOutcome.DEACTIVATED),
        )
        assertNull(deleteOutcomeMessage(DeleteOutcome.NOT_ALLOWED))
    }
}
