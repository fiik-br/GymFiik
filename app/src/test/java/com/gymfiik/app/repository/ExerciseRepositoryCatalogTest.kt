package com.gymfiik.app.repository

import com.gymfiik.app.data.local.dao.ExerciseDao
import com.gymfiik.app.data.local.dao.ExerciseLastUsedRow
import com.gymfiik.app.data.local.entities.ExerciseEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * A checagem de duplicata do seletor da ficha usa [ExerciseRepository.getAllExercises]:
 * um exercício desativado continua no catálogo (pode ser reativado) e não
 * pode ser criado de novo com o mesmo nome.
 */
class ExerciseRepositoryCatalogTest {

    @Test
    fun getAllExercisesIncludesDeactivatedRows() = runBlocking {
        val repository = ExerciseRepository(
            object : ExerciseDao {
                override fun observeActiveExercises(): Flow<List<ExerciseEntity>> = emptyFlow()
                override suspend fun getById(id: Long): ExerciseEntity? = null
                override suspend fun getByIds(ids: List<Long>): List<ExerciseEntity> = emptyList()
                override suspend fun insert(exercise: ExerciseEntity): Long = 0L
                override suspend fun getAll(): List<ExerciseEntity> = listOf(
                    exercise(1L, "Supino reto", active = true),
                    exercise(2L, "Supino inclinado", active = false),
                )
                override fun observeLastUsedAtByExercise(): Flow<List<ExerciseLastUsedRow>> =
                    emptyFlow()
                override suspend fun deleteAll() = Unit
                override suspend fun update(exercise: ExerciseEntity) = Unit
                override suspend fun countSessionUsage(exerciseId: Long): Int = 0
                override suspend fun delete(exercise: ExerciseEntity) = Unit
            },
        )

        assertEquals(
            listOf("Supino reto", "Supino inclinado"),
            repository.getAllExercises().map { it.name },
        )
        assertEquals(false, repository.getAllExercises().single { it.id == 2L }.active)
    }

    private fun exercise(id: Long, name: String, active: Boolean) = ExerciseEntity(
        id = id,
        name = name,
        primaryMuscleGroup = "Peito",
        equipment = "Barra",
        notes = null,
        photoUri = null,
        active = active,
        createdAt = 1L,
    )
}
