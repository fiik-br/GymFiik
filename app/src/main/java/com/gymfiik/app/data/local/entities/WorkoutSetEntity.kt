package com.gymfiik.app.data.local.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.gymfiik.app.domain.model.WorkoutSetType

/**
 * A logged set inside a session exercise (table `workout_sets`).
 *
 * The foreign key uses [ForeignKey.NO_ACTION] (no cascades) so recorded sets
 * are never removed implicitly. [rpe] (rate of perceived exertion) and
 * [notes] are optional; reps and weight are always recorded when logging a
 * set.
 */
@Entity(
    tableName = "workout_sets",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutSessionExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionExerciseId"],
            onDelete = ForeignKey.NO_ACTION
        )
    ],
    indices = [Index("sessionExerciseId")]
)
data class WorkoutSetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionExerciseId: Long,
    val setNumber: Int,
    val reps: Int,
    val weightKg: Double,
    val rpe: Double?,
    val notes: String?,
    val completedAt: Long,
    @ColumnInfo(defaultValue = "PRINCIPAL")
    val setType: String = WorkoutSetType.PRINCIPAL.name,
)
