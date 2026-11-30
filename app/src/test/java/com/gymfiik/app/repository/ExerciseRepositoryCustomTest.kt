package com.gymfiik.app.repository

import com.gymfiik.app.data.local.dao.ExerciseDao
import com.gymfiik.app.data.local.dao.ExerciseLastUsedRow
import com.gymfiik.app.data.local.entities.ExerciseEntity
import com.gymfiik.app.domain.model.Exercise
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExerciseRepositoryCustomTest {

    @Test
    fun newExerciseIsPersistedAsCustom() = runBlocking {
        val dao = FakeExerciseDao()
        val repository = ExerciseRepository(dao)

        val id = repository.saveExercise(Exercise(name = "Meu exercício"))

        assertTrue(dao.rows.getValue(id).custom)
        assertTrue(repository.getExerciseById(id)!!.custom)
    }

    @Test
    fun unusedCustomExerciseDeletesRowAndManagedPhoto() = runBlocking {
        val photo = "/managed/exercise.jpg"
        val dao = FakeExerciseDao(listOf(exercise(custom = true, photoUri = photo)))
        val deletedPhotos = mutableListOf<String>()
        val repository = ExerciseRepository(dao, deletedPhotos::add)

        val outcome = repository.deleteCustomExercise(1L)

        assertEquals(DeleteOutcome.DELETED, outcome)
        assertNull(dao.rows[1L])
        assertEquals(listOf(photo), deletedPhotos)
    }

    @Test
    fun usedCustomExerciseIsDeactivatedWithoutDeletingPhoto() = runBlocking {
        val photo = "/managed/exercise.jpg"
        val dao = FakeExerciseDao(
            exercises = listOf(exercise(custom = true, photoUri = photo)),
            usageCounts = mapOf(1L to 2),
        )
        val deletedPhotos = mutableListOf<String>()
        val repository = ExerciseRepository(dao, deletedPhotos::add)

        val outcome = repository.deleteCustomExercise(1L)

        assertEquals(DeleteOutcome.DEACTIVATED, outcome)
        assertFalse(dao.rows.getValue(1L).active)
        assertTrue(deletedPhotos.isEmpty())
    }

    @Test
    fun seedExerciseIsNotDeletedOrDeactivated() = runBlocking {
        val original = exercise(custom = false)
        val dao = FakeExerciseDao(listOf(original))
        val repository = ExerciseRepository(dao)

        val outcome = repository.deleteCustomExercise(1L)

        assertEquals(DeleteOutcome.NOT_ALLOWED, outcome)
        assertEquals(original, dao.rows[1L])
    }

    private fun exercise(
        custom: Boolean,
        photoUri: String? = null,
    ) = ExerciseEntity(
        id = 1L,
        name = if (custom) "Meu exercício" else "Supino reto com barra",
        primaryMuscleGroup = "Peito",
        equipment = null,
        notes = null,
        photoUri = photoUri,
        active = true,
        createdAt = 1L,
        custom = custom,
    )

    private class FakeExerciseDao(
        exercises: List<ExerciseEntity> = emptyList(),
        private val usageCounts: Map<Long, Int> = emptyMap(),
    ) : ExerciseDao {
        val rows = exercises.associateBy { it.id }.toMutableMap()

        override fun observeActiveExercises(): Flow<List<ExerciseEntity>> = emptyFlow()

        override suspend fun getById(id: Long): ExerciseEntity? = rows[id]

        override suspend fun getByIds(ids: List<Long>): List<ExerciseEntity> = ids.mapNotNull(rows::get)

        override suspend fun insert(exercise: ExerciseEntity): Long {
            val id = if (exercise.id == 0L) (rows.keys.maxOrNull() ?: 0L) + 1 else exercise.id
            rows[id] = exercise.copy(id = id)
            return id
        }

        override suspend fun getAll(): List<ExerciseEntity> = rows.values.sortedBy { it.id }

        override fun observeLastUsedAtByExercise(): Flow<List<ExerciseLastUsedRow>> = emptyFlow()

        override suspend fun countSessionUsage(exerciseId: Long): Int = usageCounts[exerciseId] ?: 0

        override suspend fun deleteAll() = rows.clear()

        override suspend fun update(exercise: ExerciseEntity) {
            rows[exercise.id] = exercise
        }

        override suspend fun delete(exercise: ExerciseEntity) {
            rows.remove(exercise.id)
        }
    }
}
