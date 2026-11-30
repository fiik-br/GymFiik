package com.gymfiik.app.domain.model

data class Exercise(
    val id: Long = 0,
    val name: String,
    val primaryMuscleGroup: String? = null,
    val equipment: String? = null,
    val notes: String? = null,
    val photoUri: String? = null,
    val active: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val custom: Boolean = false
)
