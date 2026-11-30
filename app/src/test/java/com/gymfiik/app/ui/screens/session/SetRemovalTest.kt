package com.gymfiik.app.ui.screens.session

import com.gymfiik.app.domain.model.WorkoutSet
import org.junit.Assert.assertEquals
import org.junit.Test

class SetRemovalTest {
    @Test
    fun removingLastSetFallsBackToPreviousWeight() {
        val sets = listOf(
            WorkoutSet(id = 1, sessionExerciseId = 9, setNumber = 1, reps = 10, weightKg = 90.0),
            WorkoutSet(id = 2, sessionExerciseId = 9, setNumber = 2, reps = 10, weightKg = 100.0),
        )
        val remaining = removeSetAndResequence(sets, 2)

        assertEquals(listOf(1L), remaining.map { it.id })
        assertEquals(1, remaining[0].setNumber)
        assertEquals(90.0, lastWeightForPrefill(remaining), 0.01)
    }

    @Test
    fun removingMiddleSetRenumbersFollowingSets() {
        val sets = listOf(
            WorkoutSet(id = 1, sessionExerciseId = 9, setNumber = 1, reps = 10, weightKg = 90.0),
            WorkoutSet(id = 2, sessionExerciseId = 9, setNumber = 2, reps = 10, weightKg = 100.0),
            WorkoutSet(id = 3, sessionExerciseId = 9, setNumber = 3, reps = 8, weightKg = 110.0),
        )

        val remaining = removeSetAndResequence(sets, 2)
        assertEquals(listOf(1L, 3L), remaining.map { it.id })
        assertEquals(listOf(1, 2), remaining.map { it.setNumber })
    }
}
