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
