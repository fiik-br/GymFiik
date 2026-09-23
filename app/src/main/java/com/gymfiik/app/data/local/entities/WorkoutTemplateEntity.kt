package com.gymfiik.app.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Local persistence for a workout template (table `workout_templates`).
 *
 * Templates are archived/reactivated via [active] instead of being physically
 * deleted, so sessions started from them keep a valid reference.
 */
@Entity(tableName = "workout_templates")
data class WorkoutTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val notes: String?,
    val active: Boolean,
    val createdAt: Long,
    val updatedAt: Long
)
