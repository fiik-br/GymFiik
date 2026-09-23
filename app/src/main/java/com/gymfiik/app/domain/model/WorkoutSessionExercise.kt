package com.gymfiik.app.domain.model

/**
 * Domain view of one exercise executed inside a workout session,
 * mirroring the spec's `WorkoutSessionExercise` model.
 *
 * Rows are copied from the template when the session starts, so the
 * executed exercise list and its order stay stable even if the ficha
 * is edited later ("não perder histórico ao editar exercício/ficha").
 */
data class WorkoutSessionExercise(
    val id: Long = 0,
    val sessionId: Long = 0,
    val exerciseId: Long,
    val orderIndex: Int = 0
)
