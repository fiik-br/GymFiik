package com.gymfiik.app.domain.model

/**
 * Domain view of a logged set (série) inside a session exercise,
 * mirroring the spec's `WorkoutSet` model.
 *
 * Reps and weight are always recorded when logging a set;
 * [rpe] (esforço percebido, 1–10) and [notes] are optional.
 */
data class WorkoutSet(
    val id: Long = 0,
    val sessionExerciseId: Long = 0,
    val setNumber: Int,
    val reps: Int,
    val weightKg: Double,
    val rpe: Double? = null,
    val notes: String? = null,
    val completedAt: Long = System.currentTimeMillis()
)

/**
 * How the same exercise was performed the last time it was trained
 * (in a previous, finished session) — used to pre-fill the first set
 * form of a workout so the user doesn't retype last time's numbers.
 */
data class ExerciseLastSet(
    val weightKg: Double,
    val reps: Int,
    val rpe: Double?,
)

/**
 * Heaviest set logged for one exercise in one finished session —
 * the point plotted by the progression chart.
 */
data class ExerciseProgressPoint(
    val startedAt: Long,
    val bestWeightKg: Double,
)
