package com.gymfiik.app.data.local.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * An exercise executed inside a session (table `workout_session_exercises`).
 *
 * Foreign keys use [ForeignKey.NO_ACTION] (no cascades): the database
 * refuses deletes that would orphan history. Exercise details (name, photo)
 * are read from `exercises` via [exerciseId]; exercises are deactivated, not
 * deleted, so the reference stays valid.
 */
@Entity(
    tableName = "workout_session_exercises",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.NO_ACTION
        ),
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exerciseId"],
            onDelete = ForeignKey.NO_ACTION
        )
    ],
    indices = [Index("sessionId"), Index("exerciseId")]
)
data class WorkoutSessionExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val exerciseId: Long,
    val orderIndex: Int
)
