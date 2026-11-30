package com.gymfiik.app.repository

import org.junit.Assert.assertEquals
import org.junit.Test

class ExerciseDeletionTest {
    @Test
    fun unusedCustomExerciseIsDeletedUsedOneIsDeactivated() {
        assertEquals(DeleteOutcome.DELETED, exerciseDeleteOutcome(custom = true, usageCount = 0))
        assertEquals(DeleteOutcome.DEACTIVATED, exerciseDeleteOutcome(custom = true, usageCount = 1))
        assertEquals(DeleteOutcome.NOT_ALLOWED, exerciseDeleteOutcome(custom = false, usageCount = 0))
    }
}
