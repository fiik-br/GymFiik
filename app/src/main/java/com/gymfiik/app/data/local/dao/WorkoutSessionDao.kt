package com.gymfiik.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.gymfiik.app.data.local.entities.WorkoutSessionEntity
import com.gymfiik.app.data.local.entities.WorkoutSessionExerciseEntity
import com.gymfiik.app.data.local.entities.WorkoutSetEntity
import kotlinx.coroutines.flow.Flow

/** Raw row for the profile volume chart: one logged set joined to its session date. */
data class SessionVolumeRow(
    val sessionId: Long,
    val startedAt: Long,
    val exerciseName: String?,
    val weightKg: Double,
    val reps: Int,
)

@Dao
interface WorkoutSessionDao {
    @Query("SELECT * FROM workout_sessions ORDER BY startedAt DESC, id DESC")
    fun observeSessions(): Flow<List<WorkoutSessionEntity>>

    @Query("SELECT * FROM workout_sessions WHERE id = :id")
    suspend fun getSessionById(id: Long): WorkoutSessionEntity?

    /** Latest session still running (`finishedAt` null), or null when none is. */
    @Query("SELECT * FROM workout_sessions WHERE finishedAt IS NULL ORDER BY startedAt DESC, id DESC LIMIT 1")
    suspend fun getLatestUnfinishedSession(): WorkoutSessionEntity?

    @Query("SELECT * FROM workout_session_exercises WHERE sessionId = :sessionId ORDER BY orderIndex")
    suspend fun getSessionExercises(sessionId: Long): List<WorkoutSessionExerciseEntity>

    @Query("SELECT * FROM workout_sets WHERE sessionExerciseId = :sessionExerciseId ORDER BY setNumber")
    suspend fun getSetsForSessionExercise(sessionExerciseId: Long): List<WorkoutSetEntity>

    /** All logged sets of finished sessions, with session id/date and exercise name. */
    @Query(
        "SELECT ws.id AS sessionId, ws.startedAt AS startedAt, s.weightKg AS weightKg, " +
            "s.reps AS reps, e.name AS exerciseName " +
            "FROM workout_sets s " +
            "INNER JOIN workout_session_exercises se ON se.id = s.sessionExerciseId " +
            "INNER JOIN workout_sessions ws ON ws.id = se.sessionId " +
            "LEFT JOIN exercises e ON e.id = se.exerciseId " +
            "WHERE ws.finishedAt IS NOT NULL"
    )
    fun observeSessionVolume(): Flow<List<SessionVolumeRow>>

    @Insert
    suspend fun insertSession(session: WorkoutSessionEntity): Long

    /** Updates a session; used to finish it (set finishedAt/notes). */
    @Update
    suspend fun updateSession(session: WorkoutSessionEntity)

    @Insert
    suspend fun insertSessionExercise(sessionExercise: WorkoutSessionExerciseEntity): Long

    @Insert
    suspend fun insertSet(set: WorkoutSetEntity): Long

    // Backup export/restore: full-table reads and wipes.

    @Query("SELECT * FROM workout_sessions ORDER BY id")
    suspend fun getAllSessions(): List<WorkoutSessionEntity>

    @Query("SELECT * FROM workout_session_exercises ORDER BY id")
    suspend fun getAllSessionExercises(): List<WorkoutSessionExerciseEntity>

    @Query("SELECT * FROM workout_sets ORDER BY id")
    suspend fun getAllSets(): List<WorkoutSetEntity>

    @Query("DELETE FROM workout_sessions")
    suspend fun deleteAllSessions()

    @Query("DELETE FROM workout_session_exercises")
    suspend fun deleteAllSessionExercises()

    @Query("DELETE FROM workout_sets")
    suspend fun deleteAllSets()
}
