package com.gymfiik.app.domain.model

data class WorkoutSession(
    val id: Long = 0,
    val templateId: Long? = null,
    val startedAt: Long = System.currentTimeMillis(),
    val finishedAt: Long? = null,
    val notes: String? = null
)
