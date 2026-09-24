package com.gymfiik.app.ui.screens.templates

import com.gymfiik.app.domain.model.WorkoutTemplateExercise
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Covers the ficha edit-save strategy (Task 4 review follow-up):
 * pure target/notes edits of the same lines in the same order must
 * be persisted with targeted in-place updates, while any
 * add/remove/reorder must fall back to the atomic whole-list
 * replace.
 */
class TemplateExerciseEditSelectionTest {

    private fun line(id: Long, position: Int, targetSets: Int? = null, notes: String? = null) =
        WorkoutTemplateExercise(
            id = id,
            templateId = 1L,
            exerciseId = 100 + id,
            orderIndex = position,
            targetSets = targetSets,
            notes = notes
        )

    @Test
    fun pureTargetEditSelectsOnlyChangedLines() {
        val persisted = listOf(
            line(1, 0, targetSets = 3),
            line(2, 1, targetSets = 4),
            line(3, 2, targetSets = 5)
        )
        val incoming = listOf(
            line(1, 0, targetSets = 3),
            line(2, 1, targetSets = 4, notes = "cadência lenta"),
            line(3, 2, targetSets = 6)
        )

        val targeted = targetedTemplateExerciseUpdates(persisted, incoming)

        assertNotNull(targeted)
        assertEquals(listOf(2L, 3L), targeted!!.map { it.id })
    }

    @Test
    fun unchangedListNeedsNoWrites() {
        val persisted = listOf(line(1, 0), line(2, 1))
        val incoming = listOf(line(1, 0), line(2, 1))

        val targeted = targetedTemplateExerciseUpdates(persisted, incoming)

        assertNotNull(targeted)
        assertEquals(emptyList<WorkoutTemplateExercise>(), targeted)
    }

    @Test
    fun addedOrRemovedLinesFallBackToReplace() {
        val persisted = listOf(line(1, 0))
        val added = listOf(line(1, 0), line(0, 1)) // new line has no id yet
        val removed = emptyList<WorkoutTemplateExercise>()

        assertNull(targetedTemplateExerciseUpdates(persisted, added))
        assertNull(targetedTemplateExerciseUpdates(persisted, removed))
    }

    @Test
    fun reorderedLinesFallBackToReplace() {
        val persisted = listOf(line(1, 0), line(2, 1))
        val incoming = listOf(line(2, 1), line(1, 0)) // same ids, different order

        assertNull(targetedTemplateExerciseUpdates(persisted, incoming))
    }
}
