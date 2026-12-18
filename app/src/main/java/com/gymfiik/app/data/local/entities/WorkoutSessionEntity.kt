package com.gymfiik.app.data.local.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Local persistence for a workout session execution (table `workout_sessions`).
 *
 * [templateId] is nullable so free/ad-hoc workouts can be logged without a
 * template, mirroring the domain model. When non-null, the foreign key
 * guarantees the referenced template exists; any additional business rule
 * (e.g. only starting sessions from active templates) is deliberately left to
 * the repository/use-case layers. [finishedAt] stays null while the session is
 * in progress.
 */
@Entity(
    tableName = "workout_sessions",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutTemplateEntity::class,
            parentColumns = ["id"],
            childColumns = ["templateId"],
            onDelete = ForeignKey.NO_ACTION
        )
    ],
    indices = [Index("templateId")]
)
data class WorkoutSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val templateId: Long?,
    val templateName: String? = null,
    val startedAt: Long,
    val finishedAt: Long?,
    val notes: String?,
    /** Dia perdido (epochDay) do início por dia anterior; ver domínio. */
    val missedDayEpochDay: Long? = null,
)
