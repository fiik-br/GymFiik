package com.gymfiik.app.repository

import com.gymfiik.app.data.local.entities.WorkoutTemplateExerciseEntity
import com.gymfiik.app.domain.model.WorkoutTemplateExercise
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Covers the Task 4 review follow-up primitives added in Task 7:
 * targeted template-exercise updates must keep identity, ficha
 * membership and the stable order from the stored row, and the
 * reorder helper must rewrite `orderIndex` in place (no
 * delete+reinsert) while keeping the sequence unique and stable.
 */
class TemplateExerciseUpdateTest {

    private fun line(id: Long, order: Int, templateId: Long = 1L) =
        WorkoutTemplateExerciseEntity(
            id = id,
            templateId = templateId,
            exerciseId = 100 + id,
            orderIndex = order,
            targetSets = null,
            targetRepsMin = null,
            targetRepsMax = null,
            restSeconds = null,
            notes = null
        )

    @Test
    fun targetedUpdateKeepsIdTemplateAndOrderFromStoredRow() {
        val existing = line(id = 5, order = 2).copy(targetSets = 3, notes = "antiga")
        // Caller-made junk that must be ignored by the merge.
        val incoming = WorkoutTemplateExercise(
            id = 5,
            templateId = 999,
            exerciseId = 42,
            orderIndex = 7,
            targetSets = 4,
            targetRepsMin = 8,
            targetRepsMax = 12,
            restSeconds = 90,
            notes = "nova"
        )

        val merged = mergeTemplateExerciseUpdate(existing, incoming)

        // Identity, membership and stable order preserved from the stored row.
        assertEquals(5L, merged.id)
        assertEquals(1L, merged.templateId)
        assertEquals(2, merged.orderIndex)
        // Caller-editable fields applied.
        assertEquals(42L, merged.exerciseId)
        assertEquals(4, merged.targetSets)
        assertEquals(8, merged.targetRepsMin)
        assertEquals(12, merged.targetRepsMax)
        assertEquals(90, merged.restSeconds)
        assertEquals("nova", merged.notes)
    }

    @Test
    fun targetedUpdateAppliesCallerNullsToTargets() {
        // Clearing every target is a legitimate edit (targets are optional).
        val existing = line(id = 1, order = 0).copy(
            targetSets = 4,
            targetRepsMin = 8,
            targetRepsMax = 12,
            restSeconds = 60,
            notes = "nota"
        )
        val incoming = WorkoutTemplateExercise(id = 1, exerciseId = 101)

        val merged = mergeTemplateExerciseUpdate(existing, incoming)

        assertNull(merged.targetSets)
        assertNull(merged.targetRepsMin)
        assertNull(merged.targetRepsMax)
        assertNull(merged.restSeconds)
        assertNull(merged.notes)
        assertEquals(0, merged.orderIndex)
    }

    @Test
    fun reorderMovesLineAndRenormalizesOrder() {
        val lines = listOf(line(1, 0), line(2, 1), line(3, 2), line(4, 3))

        val reordered = reorderTemplateExerciseLines(lines, templateExerciseId = 4, toPosition = 1)

        assertEquals(listOf(1L, 4L, 2L, 3L), reordered.map { it.id })
        // Unique, stable 0..n-1 sequence.
        assertEquals(List(4) { it }, reordered.map { it.orderIndex })
    }

    @Test
    fun reorderClampsOutOfBoundsPositions() {
        val lines = listOf(line(1, 0), line(2, 1), line(3, 2))

        val up = reorderTemplateExerciseLines(lines, templateExerciseId = 3, toPosition = -5)
        val down = reorderTemplateExerciseLines(lines, templateExerciseId = 1, toPosition = 99)

        assertEquals(listOf(3L, 1L, 2L), up.map { it.id })
        assertEquals(listOf(2L, 3L, 1L), down.map { it.id })
    }

    @Test
    fun reorderIsNoOpWhenAlreadyAtPosition() {
        val lines = listOf(line(1, 0), line(2, 1))

        val reordered = reorderTemplateExerciseLines(lines, templateExerciseId = 2, toPosition = 1)

        assertEquals(lines, reordered)
    }

    @Test
    fun reorderLeavesListUntouchedWhenLineIsMissing() {
        val lines = listOf(line(1, 0), line(2, 1))

        val reordered = reorderTemplateExerciseLines(lines, templateExerciseId = 404, toPosition = 0)

        assertEquals(lines, reordered)
    }

    @Test
    fun reorderOnlyTouchesLinesWhoseOrderChanged() {
        val lines = listOf(line(1, 0), line(2, 1), line(3, 2))

        val reordered = reorderTemplateExerciseLines(lines, templateExerciseId = 2, toPosition = 0)

        // Only the swapped pair moved; untouched rows keep their exact instances
        // so the repository can skip needless writes.
        assertTrue(reordered[2] === lines[2])
        assertEquals(listOf(2L, 1L, 3L), reordered.map { it.id })
    }
}
