package com.gymfiik.app.repository

import com.gymfiik.app.data.local.dao.ExerciseDao
import com.gymfiik.app.data.local.mappers.toDomain
import com.gymfiik.app.data.local.mappers.toEntity
import com.gymfiik.app.domain.model.Exercise
import com.gymfiik.app.domain.model.validateExerciseInput
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Repository for the exercise catalog — the single Room access point
 * used by the exercise ViewModels.
 *
 * History preservation rule (spec + design): exercises are never
 * physically deleted, because templates and recorded sessions
 * reference them (foreign keys block the delete). The only removal
 * flow is the soft delete [deactivateExercise] (sets `active` false),
 * and [setExerciseActive] restores an exercise. Because of that, no
 * hard-delete method is exposed here.
 *
 * ViewModels still validate input for immediate UX feedback; this
 * repository re-checks the spec rules as the last line of defense
 * before persisting, throwing [IllegalArgumentException] with a
 * user-presentable Portuguese message.
 */
class ExerciseRepository(private val dao: ExerciseDao) {

    /** Observes the catalog available for workouts, ordered by name. */
    fun observeActiveExercises(): Flow<List<Exercise>> =
        dao.observeActiveExercises().map { list -> list.map { it.toDomain() } }

    /** Returns one exercise by id, or null when it does not exist. */
    suspend fun getExerciseById(id: Long): Exercise? = dao.getById(id)?.toDomain()

    /**
     * Inserts a new exercise when [Exercise.id] is `0`, otherwise
     * updates the existing row. Returns the persisted id.
     *
     * @throws IllegalArgumentException when the name is blank
     * (spec: "nome obrigatório") or when updating an id that does not
     * exist.
     */
    suspend fun saveExercise(exercise: Exercise): Long {
        val validation = validateExerciseInput(exercise.name)
        require(validation.valid) { validation.message ?: "Exercício inválido" }

        return if (exercise.id == 0L) {
            dao.insert(exercise.toEntity())
        } else {
            require(dao.getById(exercise.id) != null) {
                "Exercício ${exercise.id} não encontrado"
            }
            dao.update(exercise.toEntity())
            exercise.id
        }
    }

    /**
     * Soft delete: deactivates the exercise so it disappears from the
     * active catalog while every template/session that references it
     * keeps a valid, intact reference. History is never destroyed.
     *
     * @throws IllegalArgumentException when the id does not exist.
     */
    suspend fun deactivateExercise(id: Long): Unit = setExerciseActive(id, active = false)

    /** Restores ([active] = true) or deactivates an exercise by id. */
    suspend fun setExerciseActive(id: Long, active: Boolean) {
        val entity = requireNotNull(dao.getById(id)) { "Exercício $id não encontrado" }
        dao.update(entity.copy(active = active))
    }
}
