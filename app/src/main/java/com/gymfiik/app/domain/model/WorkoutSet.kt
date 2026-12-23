package com.gymfiik.app.domain.model

/**
 * Marcador do papel da série no treino: aquecimento, principal,
 * back-off (série de retorno mais leve) ou falha (até a falha
 * concêntrica). O padrão para séries antigas e novas sem escolha é
 * [PRINCIPAL]; o nome do enum é o valor persistido no banco/backup.
 */
enum class WorkoutSetType {
    WARMUP,
    PRINCIPAL,
    BACKOFF,
    FAILURE;

    companion object {
        fun fromStorage(value: String?): WorkoutSetType =
            entries.firstOrNull { it.name == value } ?: PRINCIPAL
    }
}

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
    val completedAt: Long = System.currentTimeMillis(),
    val setType: WorkoutSetType = WorkoutSetType.PRINCIPAL,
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
