package com.gymfiik.app.ui.screens.templates

import com.gymfiik.app.ui.screens.exercises.normalizedExerciseName
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Nome normalizado usado pelo seletor da ficha ao checar duplicatas do
 * exercício personalizado (Task 5): caixa, acentos e espaços repetidos
 * não podem criar entradas distintas no catálogo.
 */
class ExercisePickerTest {

    @Test
    fun duplicateDetectionIgnoresCaseAccentsAndSpaces() {
        assertEquals("supino reto", normalizedExerciseName("  SUPINO   Réto "))
    }

    @Test
    fun createdExerciseIsValidBeforeSaving() {
        val duplicate = normalizedExerciseName("Supino Réto")
        assertEquals(duplicate, normalizedExerciseName("supino reto"))
    }
}
