package com.gymfiik.app.repository

import com.gymfiik.app.domain.model.WorkoutSessionExercise
import com.gymfiik.app.domain.model.WorkoutSet
import com.gymfiik.app.domain.model.WorkoutTemplateExercise
import com.gymfiik.app.ui.screens.session.sessionExercisesChanged
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Conversão da sessão executada de volta para linhas da ficha. */
class TemplateLinesFromSessionTest {

    private fun templateLine(exerciseId: Long, sets: Int? = 3, rest: Int? = 60) =
        WorkoutTemplateExercise(
            id = exerciseId * 10,
            templateId = 7,
            exerciseId = exerciseId,
            targetSets = sets,
            targetRepsMin = 8,
            targetRepsMax = 12,
            restSeconds = rest,
            notes = "nota",
        )

    private fun sessionLine(id: Long, exerciseId: Long, order: Int) =
        WorkoutSessionExercise(id = id, sessionId = 1, exerciseId = exerciseId, orderIndex = order)

    @Test
    fun preservedExercisesKeepTargetsAndNewOnesDeriveFromLoggedSets() {
        val templateLines = listOf(templateLine(1))
        val session = listOf(sessionLine(10, 2, 0), sessionLine(11, 1, 1))
        val sets = mapOf(
            10L to listOf(
                WorkoutSet(sessionExerciseId = 10, setNumber = 1, reps = 10, weightKg = 20.0),
                WorkoutSet(sessionExerciseId = 10, setNumber = 2, reps = 8, weightKg = 20.0),
            ),
            11L to listOf(
                WorkoutSet(sessionExerciseId = 11, setNumber = 1, reps = 12, weightKg = 60.0),
            ),
        )

        val result = templateLinesFromSession(7, templateLines, session, sets)

        assertEquals(listOf(2L, 1L), result.map { it.exerciseId })
        assertEquals(listOf(0, 1), result.map { it.orderIndex })
        // Nova: alvo derivado do que foi treinado hoje.
        assertEquals(2, result[0].targetSets)
        assertEquals(8, result[0].targetRepsMin)
        assertEquals(10, result[0].targetRepsMax)
        // Original: mantém séries/reps/descanso/notas da ficha.
        assertEquals(3, result[1].targetSets)
        assertEquals(60, result[1].restSeconds)
        assertEquals("nota", result[1].notes)
        assertTrue(result.all { it.templateId == 7L && it.id == 0L })
    }

    @Test
    fun addedExerciseWithoutSetsGetsOneSetTarget() {
        val result = templateLinesFromSession(
            templateId = 7,
            templateLines = emptyList(),
            sessionExercises = listOf(sessionLine(10, 5, 0)),
            setsBySessionExercise = emptyMap(),
        )

        assertEquals(1, result.single().targetSets)
        assertEquals(null, result.single().targetRepsMin)
    }

    @Test
    fun changedFlagTracksAddsAndRemovesOnly() {
        assertFalse(sessionExercisesChanged(listOf(1L, 2L), listOf(1L, 2L)))
        assertTrue(sessionExercisesChanged(listOf(1L, 2L), listOf(1L, 2L, 3L)))
        assertTrue(sessionExercisesChanged(listOf(1L, 2L), listOf(2L)))
        assertTrue(sessionExercisesChanged(listOf(1L, 2L), listOf(2L, 1L)))
    }
}
