package com.gymfiik.app.data.local.mappers

import com.gymfiik.app.data.local.entities.ExerciseEntity
import com.gymfiik.app.domain.model.Exercise

/**
 * Entity ↔ domain mappers for the exercise catalog.
 *
 * Mapping is total and one-to-one: every entity column maps to the
 * matching [Exercise] field and back, so no information is lost in
 * either direction (nullable columns map to nullable domain fields).
 */

fun ExerciseEntity.toDomain(): Exercise = Exercise(
    id = id,
    name = name,
    primaryMuscleGroup = primaryMuscleGroup,
    equipment = equipment,
    notes = notes,
    photoUri = photoUri,
    active = active,
    createdAt = createdAt,
    custom = custom
)

fun Exercise.toEntity(): ExerciseEntity = ExerciseEntity(
    id = id,
    name = name,
    primaryMuscleGroup = primaryMuscleGroup,
    equipment = equipment,
    notes = notes,
    photoUri = photoUri,
    active = active,
    createdAt = createdAt,
    custom = custom
)
