package com.gymfiik.app.ui.screens.session

import com.gymfiik.app.domain.model.Exercise
import com.gymfiik.app.domain.model.WorkoutSet
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Covers the pure logic behind the spec's "tentativa de finalizar
 * treino sem dados relevantes" rule (design doc, *Erros e estados
 * vazios*): the finish dialog warns exactly when the ongoing session
 * has no logged sets, because an empty session is permanent in the
 * append-only history once confirmed.
 */
class LoggedSetCountTest {

    private fun exercise(sets: Int, sessionExerciseId: Long = 1L): OngoingExercise {
        val exercise = Exercise(id = 10 + sessionExerciseId, name = "Exercício $sessionExerciseId")
        return OngoingExercise(
            sessionExerciseId = sessionExerciseId,
            exercise = exercise,
            sets = (1..sets).map { number ->
                WorkoutSet(setNumber = number, reps = 10, weightKg = 20.0)
            },
        )
    }

    @Test
    fun sessionWithoutExercisesHasNoLoggedSets() {
        assertEquals(0, loggedSetCount(emptyList()))
    }

    @Test
    fun exercisesWithoutSetsStillCountAsNoData() {
        assertEquals(0, loggedSetCount(listOf(exercise(sets = 0), exercise(sets = 0, sessionExerciseId = 2L))))
    }

    @Test
    fun setsAreCountedAcrossExercises() {
        val count = loggedSetCount(
            listOf(exercise(sets = 2), exercise(sets = 3, sessionExerciseId = 2L))
        )

        assertEquals(5, count)
    }
}
