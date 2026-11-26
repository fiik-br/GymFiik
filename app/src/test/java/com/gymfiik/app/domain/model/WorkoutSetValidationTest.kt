package com.gymfiik.app.domain.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutSetValidationTest {

    @Test
    fun nonFiniteWeightIsRejectedAtTheRepositoryBoundary() {
        listOf(Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY).forEach { weight ->
            assertFalse(
                "carga inválida aceita: $weight",
                validateWorkoutSetNumbers(weightKg = weight, rpe = null).valid,
            )
        }
    }

    @Test
    fun nonFiniteRpeIsRejectedAtTheRepositoryBoundary() {
        listOf(Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY).forEach { rpe ->
            assertFalse(
                "RPE inválido aceito: $rpe",
                validateWorkoutSetNumbers(weightKg = 20.0, rpe = rpe).valid,
            )
        }
    }

    @Test
    fun finiteWeightAndRpeBoundariesRemainValid() {
        assertTrue(validateWorkoutSetNumbers(weightKg = 0.0, rpe = 1.0).valid)
        assertTrue(validateWorkoutSetNumbers(weightKg = 250.5, rpe = 10.0).valid)
    }
}
