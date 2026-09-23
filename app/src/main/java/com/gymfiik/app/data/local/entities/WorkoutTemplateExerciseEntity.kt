package com.gymfiik.app.data.local.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Association between a template and one of its exercises
 * (table `workout_template_exercises`).
 *
 * Foreign keys use [ForeignKey.NO_ACTION] (no cascades): deleting an
 * exercise or a template that is still referenced fails instead of silently
 * destroying data. Target sets/reps/rest are optional guidance. Order
 * uniqueness within a template ("ordem única e estável") is enforced by the
 * repository/use-case layer, not by a DB constraint, so reordering stays
 * simple.
 */
@Entity(
    tableName = "workout_template_exercises",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutTemplateEntity::class,
            parentColumns = ["id"],
            childColumns = ["templateId"],
            onDelete = ForeignKey.NO_ACTION
        ),
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exerciseId"],
            onDelete = ForeignKey.NO_ACTION
        )
    ],
    indices = [Index("templateId"), Index("exerciseId")]
)
data class WorkoutTemplateExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val templateId: Long,
    val exerciseId: Long,
    val orderIndex: Int,
    val targetSets: Int?,
    val targetRepsMin: Int?,
    val targetRepsMax: Int?,
    val restSeconds: Int?,
    val notes: String?
)
