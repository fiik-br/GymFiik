package com.gymfiik.app.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

/**
 * Local persistence for a body metric entry (table `body_metric_entries`).
 *
 * [date] is persisted as its epoch day (`LocalDate.toEpochDay()`) through
 * [com.gymfiik.app.data.local.Converters], which keeps calendar-day semantics
 * and sorts correctly as a plain integer column. All measurement fields are
 * nullable to represent "not measured"; the "at least one physical field"
 * rule is form/repository-level validation, not a DB constraint.
 */
@Entity(tableName = "body_metric_entries")
data class BodyMetricEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: LocalDate,
    val weightKg: Double?,
    val bodyFatPercent: Double?,
    val chestCm: Double?,
    val waistCm: Double?,
    val hipCm: Double?,
    val leftArmCm: Double?,
    val rightArmCm: Double?,
    val leftThighCm: Double?,
    val rightThighCm: Double?,
    val notes: String?
)
