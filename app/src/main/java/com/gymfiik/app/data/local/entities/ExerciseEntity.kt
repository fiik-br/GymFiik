package com.gymfiik.app.data.local.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Local persistence for an exercise of the catalog (table `exercises`).
 *
 * History preservation rule (design spec): exercises referenced by templates
 * or sessions are never physically deleted; physical deletes are additionally
 * blocked by foreign keys. Only unused custom exercises can be removed;
 * seed exercises are deactivated via [active] (soft delete).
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
    val createdAt: Long,
    // v6: true for user-created exercises, false for the seed catalog.
    // Default matches the `ALTER TABLE ... DEFAULT 0` of MIGRATION_5_6.
    @ColumnInfo(defaultValue = "0") val custom: Boolean = false
)
