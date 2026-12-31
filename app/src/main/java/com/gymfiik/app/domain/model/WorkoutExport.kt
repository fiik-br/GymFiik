package com.gymfiik.app.domain.model

/**
 * Snapshot of one finished session prepared for the history CSV export:
 * the session itself, its resolved ficha name (copied at start or looked
 * up later) and each exercise with its logged sets in order.
 */
data class HistoryExportSession(
    val session: WorkoutSession,
    val templateName: String?,
    val exercises: List<HistoryExportExercise>,
)

data class HistoryExportExercise(
    val exercise: Exercise?,
    val sets: List<WorkoutSet>,
)
