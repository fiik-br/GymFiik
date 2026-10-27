package com.gymfiik.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidationResultTest {
    @Test
    fun exerciseRequiresName() {
        val result = validateExerciseInput("")
        assert(!result.valid)
    }

    // Ficha (spec): "nome obrigatório".
    @Test
    fun templateRequiresName() {
        val result = validateWorkoutTemplateInput("   ")
        assertFalse(result.valid)
        assertEquals("Nome da ficha é obrigatório", result.message)
    }

    @Test
    fun templateAcceptsName() {
        val result = validateWorkoutTemplateInput("Push A")
        assertTrue(result.valid)
        assertNull(result.message)
    }

    // ------------------------------------------------- limites de texto

    @Test
    fun exerciseAcceptsNameAtTheLimit() {
        assertTrue(validateExerciseInput("a".repeat(TextLimits.NAME)).valid)
    }

    @Test
    fun exerciseRejectsNameOverTheLimit() {
        val result = validateExerciseInput("a".repeat(TextLimits.NAME + 1))
        assertFalse(result.valid)
        assertEquals(
            "Nome do exercício: máximo de ${TextLimits.NAME} caracteres",
            result.message,
        )
    }

    @Test
    fun exerciseRejectsNotesOverTheLimit() {
        val result = validateExerciseInput("Supino", "a".repeat(TextLimits.NOTES + 1))
        assertFalse(result.valid)
        assertEquals(
            "Observações do exercício: máximo de ${TextLimits.NOTES} caracteres",
            result.message,
        )
    }

    @Test
    fun muscleGroupAndEquipmentRespectTheLimits() {
        assertTrue(
            validateExerciseInput(
                "Supino",
                primaryMuscleGroup = "Peito",
                equipment = "Barra",
            ).valid
        )
        assertFalse(
            validateExerciseInput(
                "Supino",
                equipment = "a".repeat(TextLimits.NAME + 1),
            ).valid
        )
        assertFalse(
            validateExerciseInput(
                "Supino",
                primaryMuscleGroup = "Peito\u0000",
            ).valid
        )
    }

    @Test
    fun notesAtTheLimitAreAccepted() {
        assertTrue(validateNotes("a".repeat(TextLimits.NOTES)).valid)
    }

    @Test
    fun notesAreOptionalAndAllowLineBreaks() {
        assertTrue(validateNotes(null).valid)
        assertTrue(validateNotes("").valid)
        assertTrue(validateNotes("linha 1\nlinha 2\ttab").valid)
    }

    @Test
    fun namesRejectLineBreaksAndControlCharacters() {
        assertFalse(validateExerciseInput("Supino\nreto").valid)
        assertFalse(validateExerciseInput("Supino\u0000reto").valid)
        assertFalse(validateExerciseInput("Supino\u001Breto").valid)
    }

    @Test
    fun namesRejectBidiControlCharacters() {
        val result = validateExerciseInput("Supino\u202Ereto")
        assertFalse(result.valid)
        assertEquals("Nome do exercício: caracteres não permitidos", result.message)
    }

    @Test
    fun notesRejectNullAndBellButAcceptNewline() {
        assertFalse(validateNotes("a\u0000b").valid)
        assertFalse(validateNotes("a\u0007b").valid)
        assertTrue(validateNotes("a\nb").valid)
    }

    @Test
    fun templateRejectsOversizedNameAndNotes() {
        assertFalse(validateWorkoutTemplateInput("a".repeat(TextLimits.NAME + 1)).valid)
        assertFalse(
            validateWorkoutTemplateInput(
                "Push",
                "a".repeat(TextLimits.NOTES + 1),
            ).valid
        )
    }

    // Targets are optional guidance, but filled values must be usable.
    @Test
    fun templateTargetsAcceptEmptyAndValidValues() {
        assertTrue(validateTemplateExerciseTargets(null, null, null, null).valid)
        assertTrue(validateTemplateExerciseTargets(3, 8, 12, 90).valid)
        assertTrue(validateTemplateExerciseTargets(1, 8, null, null).valid)
        assertTrue(validateTemplateExerciseTargets(null, null, null, 0).valid)
    }

    @Test
    fun templateTargetsRejectNonPositiveSetsAndReps() {
        assertFalse(validateTemplateExerciseTargets(0, null, null, null).valid)
        assertFalse(validateTemplateExerciseTargets(-1, null, null, null).valid)
        assertFalse(validateTemplateExerciseTargets(null, 0, null, null).valid)
        assertFalse(validateTemplateExerciseTargets(null, null, 0, null).valid)
    }

    @Test
    fun templateTargetsRejectRepsRangeWhereMinExceedsMax() {
        assertFalse(validateTemplateExerciseTargets(3, 12, 8, null).valid)
        assertTrue(validateTemplateExerciseTargets(3, 8, 8, null).valid)
    }

    @Test
    fun templateTargetsRejectNegativeRest() {
        assertFalse(validateTemplateExerciseTargets(null, null, null, -5).valid)
    }
}
