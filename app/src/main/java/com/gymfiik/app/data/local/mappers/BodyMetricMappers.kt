package com.gymfiik.app.data.local.mappers

import com.gymfiik.app.data.local.entities.BodyMetricEntryEntity
import com.gymfiik.app.domain.model.BodyMetricEntry

/**
 * Entity ↔ domain mappers for body metric entries.
 *
 * [BodyMetricEntry.date] keeps its `LocalDate` type on both sides:
 * the epoch-day conversion happens in
 * [com.gymfiik.app.data.local.Converters] at the database boundary,
 * so calendar-day semantics are preserved end to end. Nullable
 * measurement columns map to the nullable domain fields unchanged.
 */

fun BodyMetricEntryEntity.toDomain(): BodyMetricEntry = BodyMetricEntry(
    id = id,
    date = date,
    weightKg = weightKg,
    bodyFatPercent = bodyFatPercent,
    chestCm = chestCm,
    waistCm = waistCm,
    hipCm = hipCm,
    leftArmCm = leftArmCm,
    rightArmCm = rightArmCm,
    leftThighCm = leftThighCm,
    rightThighCm = rightThighCm,
    notes = notes
)

fun BodyMetricEntry.toEntity(): BodyMetricEntryEntity = BodyMetricEntryEntity(
    id = id,
    date = date,
    weightKg = weightKg,
    bodyFatPercent = bodyFatPercent,
    chestCm = chestCm,
    waistCm = waistCm,
    hipCm = hipCm,
    leftArmCm = leftArmCm,
    rightArmCm = rightArmCm,
    leftThighCm = leftThighCm,
    rightThighCm = rightThighCm,
    notes = notes
)
