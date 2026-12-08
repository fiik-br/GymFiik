package com.gymfiik.app.domain.model

data class WorkoutTemplate(
    val id: Long = 0,
    val name: String,
    val notes: String? = null,
    val active: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val sortOrder: Int = 0,
    /** Dias da semana em que a ficha se repete (bitmask; 0 = qualquer dia). */
    val weekdayMask: Int = 0
)
