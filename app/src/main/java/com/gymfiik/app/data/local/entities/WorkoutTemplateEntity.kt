package com.gymfiik.app.data.local.entities

import androidx.room.ColumnInfo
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
    val updatedAt: Long,
    // v6: manual ordering of the fichas. The default must match the
    // `ALTER TABLE ... DEFAULT 0` used by MIGRATION_5_6 so Room's migration
    // validation accepts the upgraded schema.
    @ColumnInfo(defaultValue = "0") val sortOrder: Int = 0,
    // v8: dias da semana em que a ficha se repete (bitmask; 0 = qualquer
    // dia). O default precisa bater com o `DEFAULT 0` de MIGRATION_7_8.
    @ColumnInfo(defaultValue = "0") val weekdayMask: Int = 0
)
