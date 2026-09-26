package com.gymfiik.app.domain.model

data class WorkoutSession(
    val id: Long = 0,
    val templateId: Long? = null,
    val startedAt: Long = System.currentTimeMillis(),
    val finishedAt: Long? = null,
    val notes: String? = null
)

/**
 * One logged set joined to its session date — the input of the profile
 * volume chart ("treinos e cargas" por dia/semana/mês/ano). Volume of a
 * point is [weightKg] × [reps].
 */
data class SessionVolumePoint(
    val startedAt: Long,
    val weightKg: Double,
    val reps: Int,
)
