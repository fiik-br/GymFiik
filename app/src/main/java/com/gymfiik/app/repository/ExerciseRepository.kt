package com.gymfiik.app.repository

import com.gymfiik.app.data.local.dao.ExerciseDao
import com.gymfiik.app.data.local.entities.ExerciseEntity
import com.gymfiik.app.data.local.mappers.toDomain
import com.gymfiik.app.data.local.mappers.toEntity
import com.gymfiik.app.domain.model.Exercise
import com.gymfiik.app.domain.model.validateExerciseInput
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class DeleteOutcome { DELETED, DEACTIVATED, NOT_ALLOWED }

fun exerciseDeleteOutcome(custom: Boolean, usageCount: Int): DeleteOutcome = when {
    !custom -> DeleteOutcome.NOT_ALLOWED
    usageCount > 0 -> DeleteOutcome.DEACTIVATED
    else -> DeleteOutcome.DELETED
}

/**
 * Merges an incoming exercise edit into the persisted row: catalog
 * fields (name, muscle group, equipment, notes, photo) come from the
 * caller, while identity and lifecycle (`createdAt`, `active`) are
 * preserved from [existing]. A caller that constructs a domain object
 * without loading it first (defaults: `active = true`,
 * `createdAt = now`) can therefore neither falsify the creation date
 * nor silently reactivate a deactivated exercise — activation
 * changes go through
 * [ExerciseRepository.setExerciseActive]/[ExerciseRepository.deactivateExercise].
 */
internal fun mergeExerciseUpdate(
    existing: ExerciseEntity,
    incoming: Exercise
): ExerciseEntity = existing.copy(
    name = incoming.name,
    primaryMuscleGroup = incoming.primaryMuscleGroup,
    equipment = incoming.equipment,
    notes = incoming.notes,
    photoUri = incoming.photoUri
)

/**
 * Repository for the exercise catalog — the single Room access point
 * used by the exercise ViewModels.
 *
 * History preservation rule (spec + design): seed exercises are only
 * deactivated. A custom exercise with no session usage can be physically
 * deleted with its managed photo; session usage makes [deleteCustomExercise]
 * deactivate it instead, preserving every historical reference.
 * [setExerciseActive] restores a deactivated exercise.
 *
 * ViewModels still validate input for immediate UX feedback; this
 * repository re-checks the spec rules as the last line of defense
 * before persisting, throwing [IllegalArgumentException] with a
 * user-presentable Portuguese message.
 */
class ExerciseRepository(
    private val dao: ExerciseDao,
    private val deleteManagedPhoto: ((String) -> Unit)? = null,
) {

    /** Observes the catalog available for workouts, ordered by name. */
    fun observeActiveExercises(): Flow<List<Exercise>> =
        dao.observeActiveExercises().map { list -> list.map { it.toDomain() } }

    /**
     * Every catalog row, deactivated ones included. Duplicate checks must
     * use this: a same-name exercise that was archived is still a duplicate
     * and can be reactivated, so it must not be silently created again.
     */
    suspend fun getAllExercises(): List<Exercise> =
        dao.getAll().map { it.toDomain() }

    /** When each exercise was last trained (exerciseId → session start). */
    fun observeLastUsedAtByExerciseId(): Flow<Map<Long, Long>> =
        dao.observeLastUsedAtByExercise().map { rows ->
            rows.associate { it.exerciseId to it.lastUsedAt }
        }

    /** Returns one exercise by id, or null when it does not exist. */
    suspend fun getExerciseById(id: Long): Exercise? = dao.getById(id)?.toDomain()

    /**
     * Returns the exercises with the given ids, any active state
     * included (fichas and history keep referencing deactivated
     * exercises). Ids without a matching row are simply absent from
     * the result; an empty id list short-circuits to an empty result.
     */
    suspend fun getExercisesByIds(ids: List<Long>): List<Exercise> =
        if (ids.isEmpty()) emptyList() else dao.getByIds(ids).map { it.toDomain() }

    /**
     * Inserts a new exercise when [Exercise.id] is `0`, otherwise
     * updates the existing row. Returns the persisted id.
     *
     * On update, the stored `createdAt` and `active` values are
     * preserved from the persisted row (see [mergeExerciseUpdate]), so
     * an edit can never falsify the creation date or silently
     * reactivate a deactivated exercise; changing the active state is
     * only possible through [setExerciseActive].
     *
     * @throws IllegalArgumentException when the name is blank
     * (spec: "nome obrigatório"), a text exceeds the size limit or
     * carries forbidden control characters, or when updating an id
     * that does not exist.
     */
    suspend fun saveExercise(exercise: Exercise): Long {
        val validation = validateExerciseInput(
            exercise.name,
            exercise.notes,
            exercise.primaryMuscleGroup,
            exercise.equipment,
        )
        require(validation.valid) { validation.message ?: "Exercício inválido" }

        return if (exercise.id == 0L) {
            dao.insert(exercise.copy(custom = true).toEntity())
        } else {
            val existing = requireNotNull(dao.getById(exercise.id)) {
                "Exercício ${exercise.id} não encontrado"
            }
            dao.update(mergeExerciseUpdate(existing, exercise))
            exercise.id
        }
    }

    /**
     * Deletes a custom exercise when no session uses it, including its
     * managed photo in the same Room transaction. With session usage it is
     * deactivated instead. Seed rows return [DeleteOutcome.NOT_ALLOWED].
     */
    suspend fun deleteCustomExercise(id: Long): DeleteOutcome {
        val exercise = requireNotNull(dao.getById(id)) { "Exercício $id não encontrado" }
        val outcome = exerciseDeleteOutcome(
            custom = exercise.custom,
            usageCount = dao.countSessionUsage(id),
        )
        when (outcome) {
            DeleteOutcome.NOT_ALLOWED -> Unit
            DeleteOutcome.DEACTIVATED -> deactivateExercise(id)
            DeleteOutcome.DELETED -> {
                if (exercise.photoUri != null) {
                    checkNotNull(deleteManagedPhoto) { "Armazenamento de fotos indisponível" }
                }
                dao.deleteWithPhoto(exercise) { path -> deleteManagedPhoto?.invoke(path) }
            }
        }
        return outcome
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
