package com.gymfiik.app.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Local persistence for an exercise of the catalog (table `exercises`).
 *
 * History preservation rule (design spec): exercises referenced by templates
 * or sessions are never physically deleted; they are deactivated via
 * [active] (soft delete). Physical deletes are additionally blocked by the
 * foreign keys declared on the child tables.
 */
@Entity(tableName = "exercises")
data class ExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val primaryMuscleGroup: String?,
    val equipment: String?,
    val notes: String?,
    val photoUri: String?,
    val active: Boolean,
    val createdAt: Long
)
