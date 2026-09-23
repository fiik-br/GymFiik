package com.gymfiik.app.repository

import com.gymfiik.app.data.local.entities.ExerciseEntity
import com.gymfiik.app.data.local.entities.WorkoutTemplateEntity
import com.gymfiik.app.domain.model.Exercise
import com.gymfiik.app.domain.model.WorkoutTemplate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Covers the review round-1 merge fix: repository update flows must
 * preserve lifecycle fields (`createdAt`, `active`) from the stored
 * row, so a caller that constructs a domain object with defaults
 * (`active = true`, `createdAt = now`) cannot falsify the creation
 * date or silently reactivate a deactivated exercise / archived
 * ficha. Caller-editable fields must still come from the caller.
 */
class RepositoryUpdateMergeTest {

    @Test
    fun exerciseUpdateKeepsCreatedAtAndActiveFromStoredRow() {
        val existing = ExerciseEntity(
            id = 7L,
            name = "Antigo",
            primaryMuscleGroup = null,
            equipment = null,
            notes = null,
            photoUri = null,
            active = false,
            createdAt = 123L
        )
        // Caller never loaded the row: defaults are active = true,
        // createdAt = now. The merge must ignore both.
        val incoming = Exercise(
            id = 7L,
            name = "Remada curvada",
            primaryMuscleGroup = "Costas",
            equipment = "Barra",
            notes = "nova nota",
            photoUri = "file:///data/user/0/com.gymfiik.app/files/exercises/remada.jpg"
        )

        val merged = mergeExerciseUpdate(existing, incoming)

        // Lifecycle preserved from the stored row.
        assertEquals(123L, merged.createdAt)
        assertFalse(merged.active)
        // Identity preserved.
        assertEquals(7L, merged.id)
        // Caller-editable fields applied.
        assertEquals("Remada curvada", merged.name)
        assertEquals("Costas", merged.primaryMuscleGroup)
        assertEquals("Barra", merged.equipment)
        assertEquals("nova nota", merged.notes)
        assertEquals(
            "file:///data/user/0/com.gymfiik.app/files/exercises/remada.jpg",
            merged.photoUri
        )
    }

    @Test
    fun exerciseUpdateAppliesCallerNullsToEditableFields() {
        val existing = ExerciseEntity(
            id = 2L,
            name = "Peck deck",
            primaryMuscleGroup = "Peito",
            equipment = "Máquina",
            notes = "antiga",
            photoUri = "file:///old.jpg",
            active = true,
            createdAt = 10L
        )
        // Clearing the photo (Task 6 "remover foto") and other
        // optional fields is a legitimate edit.
        val incoming = Exercise(id = 2L, name = "Peck deck")

        val merged = mergeExerciseUpdate(existing, incoming)

        assertNull(merged.primaryMuscleGroup)
        assertNull(merged.equipment)
        assertNull(merged.notes)
        assertNull(merged.photoUri)
        assertTrue(merged.active)
        assertEquals(10L, merged.createdAt)
        assertEquals(2L, merged.id)
    }

    @Test
    fun templateUpdateKeepsCreatedAtAndActiveFromStoredRow() {
        val existing = WorkoutTemplateEntity(
            id = 3L,
            name = "Antigo",
            notes = "velha",
            active = false,
            createdAt = 111L,
            updatedAt = 222L
        )
        // Caller never loaded the archived ficha: defaults are
        // active = true, createdAt = now. The merge must ignore both.
        val incoming = WorkoutTemplate(id = 3L, name = "Push A", notes = "nova")

        val merged = mergeTemplateUpdate(existing, incoming, updatedAt = 999L)

        // Lifecycle preserved from the stored row — no silent reactivation.
        assertEquals(111L, merged.createdAt)
        assertFalse(merged.active)
        // Identity preserved; updatedAt bumped by the caller-provided moment.
        assertEquals(3L, merged.id)
        assertEquals(999L, merged.updatedAt)
        // Caller-editable fields applied.
        assertEquals("Push A", merged.name)
        assertEquals("nova", merged.notes)
    }
}
