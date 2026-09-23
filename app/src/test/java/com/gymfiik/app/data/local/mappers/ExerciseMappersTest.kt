package com.gymfiik.app.data.local.mappers

import com.gymfiik.app.data.local.entities.ExerciseEntity
import com.gymfiik.app.domain.model.Exercise
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExerciseMappersTest {

    private val entity = ExerciseEntity(
        id = 1L,
        name = "Supino reto",
        primaryMuscleGroup = "Peito",
        equipment = "Barra",
        notes = "Foco na fase excêntrica",
        photoUri = "file:///data/user/0/com.gymfiik.app/files/exercises/supino.jpg",
        active = false,
        createdAt = 123L
    )

    @Test
    fun mapsEntityToDomain() {
        val domain = entity.toDomain()

        assertEquals(1L, domain.id)
        assertEquals("Supino reto", domain.name)
        assertEquals("Peito", domain.primaryMuscleGroup)
        assertEquals("Barra", domain.equipment)
        assertEquals("Foco na fase excêntrica", domain.notes)
        assertEquals("file:///data/user/0/com.gymfiik.app/files/exercises/supino.jpg", domain.photoUri)
        assertFalse(domain.active)
        assertEquals(123L, domain.createdAt)
    }

    @Test
    fun mapsDomainToEntity() {
        val domain = Exercise(
            id = 7L,
            name = "Remada curvada",
            primaryMuscleGroup = "Costas",
            equipment = "Barra",
            notes = null,
            photoUri = null,
            active = true,
            createdAt = 456L
        )

        val mapped = domain.toEntity()

        assertEquals(7L, mapped.id)
        assertEquals("Remada curvada", mapped.name)
        assertEquals("Costas", mapped.primaryMuscleGroup)
        assertEquals("Barra", mapped.equipment)
        assertNull(mapped.notes)
        assertNull(mapped.photoUri)
        assertTrue(mapped.active)
        assertEquals(456L, mapped.createdAt)
    }

    @Test
    fun mapsBriefExampleEntity() {
        val domain = ExerciseEntity(1, "Supino", null, null, null, null, true, 123L).toDomain()

        assertEquals("Supino", domain.name)
        assertNull(domain.primaryMuscleGroup)
        assertNull(domain.equipment)
        assertNull(domain.notes)
        assertNull(domain.photoUri)
        assertTrue(domain.active)
        assertEquals(123L, domain.createdAt)
    }

    @Test
    fun roundTripPreservesAllFields() {
        assertEquals(entity, entity.toDomain().toEntity())

        val domain = entity.toDomain()
        assertEquals(domain, domain.toEntity().toDomain())
    }
}
