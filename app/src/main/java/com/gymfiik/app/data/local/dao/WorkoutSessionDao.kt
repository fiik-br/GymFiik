package com.gymfiik.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.gymfiik.app.data.local.entities.WorkoutSessionEntity
import com.gymfiik.app.data.local.entities.WorkoutSessionExerciseEntity
import com.gymfiik.app.data.local.entities.WorkoutSetEntity
import kotlinx.coroutines.flow.Flow

/** Raw row: most recent finished session per template (ficha). */
data class TemplateLastSessionRow(
    val templateId: Long,
    val lastStartedAt: Long,
)

/** Raw row: heaviest set of one exercise per finished session. */
data class ExerciseProgressRow(
    val startedAt: Long,
    val bestWeightKg: Double,
)

/** Raw row for the profile volume chart: one logged set joined to its session date. */
data class SessionVolumeRow(
    val sessionId: Long,
    val startedAt: Long,
    val exerciseName: String?,
    val weightKg: Double,
    val reps: Int,
)

/** Raw row: the most recent set of one exercise in a finished session. */
data class LastSetForExerciseRow(
    val weightKg: Double,
    val reps: Int,
    val rpe: Double?,
)

data class TemplateSetProgressRow(
    val templateId: Long,
    val completedSets: Int,
    val targetSets: Int,
)

@Dao
interface WorkoutSessionDao {
    @Query("SELECT * FROM workout_sessions ORDER BY startedAt DESC, id DESC")
    fun observeSessions(): Flow<List<WorkoutSessionEntity>>

    /** Home summary: one ongoing workout, not the whole session history. */
    @Query("SELECT * FROM workout_sessions WHERE finishedAt IS NULL ORDER BY startedAt DESC, id DESC LIMIT 1")
    fun observeLatestUnfinishedSession(): Flow<WorkoutSessionEntity?>

    /** Home summary: latest finished workout, not the whole session history. */
    @Query("SELECT * FROM workout_sessions WHERE finishedAt IS NOT NULL ORDER BY startedAt DESC, id DESC LIMIT 1")
    fun observeLatestFinishedSession(): Flow<WorkoutSessionEntity?>

    @Query("SELECT * FROM workout_sessions WHERE id = :id")
    suspend fun getSessionById(id: Long): WorkoutSessionEntity?

    @Query(
        "SELECT * FROM workout_sessions " +
            "WHERE templateId = :templateId AND finishedAt IS NULL LIMIT 1",
    )
    suspend fun getUnfinishedSessionForTemplate(templateId: Long): WorkoutSessionEntity?

    @Query(
        "UPDATE workout_sessions SET templateId = NULL " +
            "WHERE templateId = :templateId AND finishedAt IS NOT NULL",
    )
    suspend fun detachFinishedSessionsFromTemplate(templateId: Long)

    /** Latest session still running (`finishedAt` null), or null when none is. */
    @Query("SELECT * FROM workout_sessions WHERE finishedAt IS NULL ORDER BY startedAt DESC, id DESC LIMIT 1")
    suspend fun getLatestUnfinishedSession(): WorkoutSessionEntity?

    /** Quantos treinos foram concluídos no intervalo [start, end). */
    @Query(
        "SELECT COUNT(*) FROM workout_sessions " +
            "WHERE finishedAt IS NOT NULL AND finishedAt >= :start AND finishedAt < :end"
    )
    suspend fun countFinishedSessionsBetween(start: Long, end: Long): Int

    @Query(
        "SELECT t.id AS templateId, " +
            "COALESCE((SELECT SUM(te.targetSets) FROM workout_template_exercises te " +
            "WHERE te.templateId = t.id), 0) AS targetSets, " +
            "COALESCE((SELECT COUNT(*) FROM workout_sets s " +
            "INNER JOIN workout_session_exercises se ON se.id = s.sessionExerciseId " +
            "WHERE (:includeWarmups = 1 OR s.setType != 'WARMUP') " +
            "AND se.sessionId = (SELECT ws.id FROM workout_sessions ws " +
            "WHERE ws.templateId = t.id AND ws.finishedAt IS NOT NULL " +
            "ORDER BY ws.startedAt DESC, ws.id DESC LIMIT 1)), 0) AS completedSets " +
            "FROM workout_templates t"
    )
    fun observeTemplateSetProgress(includeWarmups: Boolean): Flow<List<TemplateSetProgressRow>>

    @Query("SELECT * FROM workout_session_exercises WHERE id = :id")
    suspend fun getSessionExerciseById(id: Long): WorkoutSessionExerciseEntity?

    @Query("SELECT * FROM workout_sets WHERE id = :setId")
    suspend fun getSetById(setId: Long): WorkoutSetEntity?

    @Query("SELECT * FROM workout_session_exercises WHERE sessionId = :sessionId ORDER BY orderIndex")
    suspend fun getSessionExercises(sessionId: Long): List<WorkoutSessionExerciseEntity>

    @Query("SELECT * FROM workout_sets WHERE sessionExerciseId = :sessionExerciseId ORDER BY setNumber")
    suspend fun getSetsForSessionExercise(sessionExerciseId: Long): List<WorkoutSetEntity>

    /** All sets of one session in one statement, grouped by the repository. */
    @Query(
        "SELECT s.* FROM workout_sets s " +
            "INNER JOIN workout_session_exercises se ON se.id = s.sessionExerciseId " +
            "WHERE se.sessionId = :sessionId " +
            "ORDER BY se.orderIndex, se.id, s.setNumber, s.id"
    )
    suspend fun getSetsForSession(sessionId: Long): List<WorkoutSetEntity>

    /** All logged sets of finished sessions, with session id/date and exercise name. */
    @Query(
        "SELECT ws.id AS sessionId, ws.startedAt AS startedAt, s.weightKg AS weightKg, " +
            "s.reps AS reps, e.name AS exerciseName " +
            "FROM workout_sets s " +
            "INNER JOIN workout_session_exercises se ON se.id = s.sessionExerciseId " +
            "INNER JOIN workout_sessions ws ON ws.id = se.sessionId " +
            "LEFT JOIN exercises e ON e.id = se.exerciseId " +
            "WHERE ws.finishedAt IS NOT NULL " +
            "AND (:includeWarmups = 1 OR s.setType != 'WARMUP')"
    )
    fun observeSessionVolume(includeWarmups: Boolean): Flow<List<SessionVolumeRow>>

    @Query(
        "SELECT " +
            "(SELECT COALESCE(SUM(s.weightKg * s.reps * (1 + MIN(s.reps, 20) / 100.0) * 0.1), 0) " +
            "FROM workout_sets s " +
            "INNER JOIN workout_session_exercises se ON se.id = s.sessionExerciseId " +
            "INNER JOIN workout_sessions ws ON ws.id = se.sessionId " +
            "WHERE ws.finishedAt IS NOT NULL " +
            "AND (:includeWarmups = 1 OR s.setType != 'WARMUP')) " +
            "+ (SELECT COALESCE(SUM(xpAwarded), 0) FROM task_completions) " +
            "+ (SELECT COALESCE(SUM(xpAwarded), 0) FROM challenge_milestones) " +
            "+ (SELECT COALESCE(SUM(rewardXp), 0) FROM weekly_chests)"
    )
    fun observeRankingPoints(includeWarmups: Boolean): Flow<Double?>

    /**
     * XP acumulado (tarefas + marcos de desafio + baús): o combustível
     * do Companheiro, separado dos pontos de volume do ranking.
     */
    @Query(
        "SELECT " +
            "(SELECT COALESCE(SUM(xpAwarded), 0) FROM task_completions) " +
            "+ (SELECT COALESCE(SUM(xpAwarded), 0) FROM challenge_milestones) " +
            "+ (SELECT COALESCE(SUM(rewardXp), 0) FROM weekly_chests)",
    )
    fun observeTotalXp(): Flow<Int?>

    /**
     * Last set logged for [exerciseId] in a finished session other than
     * [excludeSessionId] — the seed of the first-set pre-fill ("repeat
     * last time"). Returns null when the exercise was never trained.
     */
    @Query(
        "SELECT s.weightKg AS weightKg, s.reps AS reps, s.rpe AS rpe " +
            "FROM workout_sets s " +
            "INNER JOIN workout_session_exercises se ON se.id = s.sessionExerciseId " +
            "INNER JOIN workout_sessions ws ON ws.id = se.sessionId " +
            "WHERE se.exerciseId = :exerciseId AND ws.finishedAt IS NOT NULL " +
            "AND s.setType != 'WARMUP' " +
            "AND ws.id != :excludeSessionId " +
            "ORDER BY ws.startedAt DESC, s.setNumber DESC LIMIT 1"
    )
    suspend fun getLastSetForExercise(exerciseId: Long, excludeSessionId: Long): LastSetForExerciseRow?

    /**
     * Start moment of the last finished session per template — the
     * "treinei esta ficha há N dias" info on the ficha list.
     */
    @Query(
        "SELECT templateId AS templateId, MAX(startedAt) AS lastStartedAt " +
            "FROM workout_sessions " +
            "WHERE templateId IS NOT NULL AND finishedAt IS NOT NULL " +
            "GROUP BY templateId"
    )
    fun observeLastSessionByTemplate(): Flow<List<TemplateLastSessionRow>>

    /**
     * Distinct exercises performed in finished sessions — the filter
     * chips of the history ("como esse exercício evoluiu").
     */
    @Query(
        "SELECT DISTINCT se.exerciseId AS exerciseId FROM workout_session_exercises se " +
            "INNER JOIN workout_sessions ws ON ws.id = se.sessionId " +
            "WHERE ws.finishedAt IS NOT NULL"
    )
    fun observeExercisesUsedInSessions(): Flow<List<Long>>

    /** Sessions where [exerciseId] was performed, most recent first. */
    @Query(
        "SELECT ws.* FROM workout_sessions ws " +
            "INNER JOIN workout_session_exercises se ON se.sessionId = ws.id " +
            "WHERE se.exerciseId = :exerciseId " +
            "ORDER BY ws.startedAt DESC"
    )
    fun observeSessionsForExercise(exerciseId: Long): Flow<List<WorkoutSessionEntity>>

    /**
     * Heaviest set per finished session for [exerciseId], oldest
     * first — the points of the progression chart.
     */
    @Query(
        "SELECT ws.startedAt AS startedAt, MAX(s.weightKg) AS bestWeightKg " +
            "FROM workout_sets s " +
            "INNER JOIN workout_session_exercises se ON se.id = s.sessionExerciseId " +
            "INNER JOIN workout_sessions ws ON ws.id = se.sessionId " +
            "WHERE se.exerciseId = :exerciseId AND ws.finishedAt IS NOT NULL " +
            "AND (:includeWarmups = 1 OR s.setType != 'WARMUP') " +
            "GROUP BY ws.id ORDER BY ws.startedAt ASC"
    )
    fun observeExerciseProgress(exerciseId: Long, includeWarmups: Boolean): Flow<List<ExerciseProgressRow>>

    /** Heaviest set ever logged for [exerciseId] (finished sessions). */
    @Query(
        "SELECT MAX(s.weightKg) FROM workout_sets s " +
            "INNER JOIN workout_session_exercises se ON se.id = s.sessionExerciseId " +
            "INNER JOIN workout_sessions ws ON ws.id = se.sessionId " +
            "WHERE se.exerciseId = :exerciseId AND ws.finishedAt IS NOT NULL " +
            "AND (:includeWarmups = 1 OR s.setType != 'WARMUP')"
    )
    fun observeBestWeightForExercise(exerciseId: Long, includeWarmups: Boolean): Flow<Double?>

    /**
     * Best estimated 1RM for [exerciseId] using Epley (reps capped at
     * 30, matching the app's Carga 1RM tool). Bodyweight/zero-load sets
     * do not produce an estimate.
     */
    @Query(
        "SELECT MAX(CASE WHEN s.weightKg > 0 AND s.reps > 0 " +
            "THEN s.weightKg * (1 + MIN(s.reps, 30) / 30.0) END) " +
            "FROM workout_sets s " +
            "INNER JOIN workout_session_exercises se ON se.id = s.sessionExerciseId " +
            "INNER JOIN workout_sessions ws ON ws.id = se.sessionId " +
            "WHERE se.exerciseId = :exerciseId AND ws.finishedAt IS NOT NULL " +
            "AND (:includeWarmups = 1 OR s.setType != 'WARMUP')"
    )
    fun observeBestEstimatedOneRmForExercise(exerciseId: Long, includeWarmups: Boolean): Flow<Double?>

    /** Melhor carga em sessões concluídas antes de [excludeSessionId]. */
    @Query(
        "SELECT MAX(s.weightKg) FROM workout_sets s " +
            "INNER JOIN workout_session_exercises se ON se.id = s.sessionExerciseId " +
            "INNER JOIN workout_sessions ws ON ws.id = se.sessionId " +
            "WHERE se.exerciseId = :exerciseId AND ws.finishedAt IS NOT NULL " +
            "AND (:includeWarmups = 1 OR s.setType != 'WARMUP') " +
            "AND ws.id != :excludeSessionId"
    )
    suspend fun getBestWeightForExerciseExcluding(
        exerciseId: Long,
        excludeSessionId: Long,
        includeWarmups: Boolean,
    ): Double?

    /** Melhor carga antes de [beforeStartedAt] (recordes por sessão no histórico). */
    @Query(
        "SELECT MAX(s.weightKg) FROM workout_sets s " +
            "INNER JOIN workout_session_exercises se ON se.id = s.sessionExerciseId " +
            "INNER JOIN workout_sessions ws ON ws.id = se.sessionId " +
            "WHERE se.exerciseId = :exerciseId AND ws.finishedAt IS NOT NULL " +
            "AND ws.startedAt < :beforeStartedAt AND ws.id != :excludeSessionId " +
            "AND (:includeWarmups = 1 OR s.setType != 'WARMUP')"
    )
    suspend fun getBestWeightForExerciseBefore(
        exerciseId: Long,
        excludeSessionId: Long,
        beforeStartedAt: Long,
        includeWarmups: Boolean,
    ): Double?

    @Insert
    suspend fun insertSession(session: WorkoutSessionEntity): Long

    /** Updates a session; used to finish it (set finishedAt/notes). */
    @Update
    suspend fun updateSession(session: WorkoutSessionEntity)

    @Insert
    suspend fun insertSessionExercise(sessionExercise: WorkoutSessionExerciseEntity): Long

    @Update
    suspend fun updateSessionExercise(sessionExercise: WorkoutSessionExerciseEntity)

    @Query("DELETE FROM workout_session_exercises WHERE id = :id")
    suspend fun deleteSessionExerciseById(id: Long)

    @Query("DELETE FROM workout_sets WHERE sessionExerciseId = :sessionExerciseId")
    suspend fun deleteSetsForSessionExercise(sessionExerciseId: Long)

    @Insert
    suspend fun insertSet(set: WorkoutSetEntity): Long

    @Update
    suspend fun updateSet(set: WorkoutSetEntity)

    /**
     * Removes one logged set (the "Desfazer" of the set snackbar).
     * Unlike the backup restore wipes, this is a targeted single-row
     * delete inside the active workout.
     */
    @Query("DELETE FROM workout_sets WHERE id = :setId")
    suspend fun deleteSetById(setId: Long)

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
