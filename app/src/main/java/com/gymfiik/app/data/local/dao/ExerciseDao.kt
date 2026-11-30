package com.gymfiik.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.gymfiik.app.data.local.entities.ExerciseEntity
import kotlinx.coroutines.flow.Flow

/** Raw row: the last finished session that used one exercise. */
data class ExerciseLastUsedRow(
    val exerciseId: Long,
    val lastUsedAt: Long,
)

@Dao
interface ExerciseDao {
    @Query("SELECT * FROM exercises WHERE active = 1 ORDER BY name")
    fun observeActiveExercises(): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercises WHERE id = :id")
    suspend fun getById(id: Long): ExerciseEntity?

    /**
     * Added in Task 7: ficha forms resolve the names of their lines
     * in one query. Includes deactivated exercises on purpose — a
     * ficha keeps referencing them (history preservation), so the
     * form must still show their names.
     */
    @Query("SELECT * FROM exercises WHERE id IN (:ids)")
    suspend fun getByIds(ids: List<Long>): List<ExerciseEntity>

    @Insert
    suspend fun insert(exercise: ExerciseEntity): Long

    /** Backup export: every exercise, archived/deactivated included. */
    @Query("SELECT * FROM exercises ORDER BY id")
    suspend fun getAll(): List<ExerciseEntity>

    /** When each exercise was last trained in a finished session. */
    @Query(
        "SELECT se.exerciseId AS exerciseId, MAX(ws.startedAt) AS lastUsedAt " +
            "FROM workout_session_exercises se " +
            "INNER JOIN workout_sessions ws ON ws.id = se.sessionId " +
            "WHERE ws.finishedAt IS NOT NULL " +
            "GROUP BY se.exerciseId"
    )
    fun observeLastUsedAtByExercise(): Flow<List<ExerciseLastUsedRow>>

    /** Backup restore: wipes the catalog before the import. */
    @Query("DELETE FROM exercises")
    suspend fun deleteAll()

    /** Updates an exercise; also used for soft delete (active = false). */
    @Update
    suspend fun update(exercise: ExerciseEntity)

    @Query("SELECT COUNT(*) FROM workout_session_exercises WHERE exerciseId = :exerciseId")
    suspend fun countSessionUsage(exerciseId: Long): Int

    @Delete
    suspend fun delete(exercise: ExerciseEntity)

    /** Row removal and managed-photo cleanup either both succeed or roll back. */
    @Transaction
    suspend fun deleteWithPhoto(exercise: ExerciseEntity, deleteManagedPhoto: (String) -> Unit) {
        delete(exercise)
        exercise.photoUri?.let(deleteManagedPhoto)
    }
}
