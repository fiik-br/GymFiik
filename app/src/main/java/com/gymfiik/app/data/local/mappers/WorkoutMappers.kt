package com.gymfiik.app.data.local.mappers

import com.gymfiik.app.data.local.entities.WorkoutSessionEntity
import com.gymfiik.app.data.local.entities.WorkoutSessionExerciseEntity
import com.gymfiik.app.data.local.entities.WorkoutSetEntity
import com.gymfiik.app.data.local.entities.WorkoutTemplateEntity
import com.gymfiik.app.data.local.entities.WorkoutTemplateExerciseEntity
import com.gymfiik.app.domain.model.WorkoutSession
import com.gymfiik.app.domain.model.WorkoutSessionExercise
import com.gymfiik.app.domain.model.WorkoutSet
import com.gymfiik.app.domain.model.WorkoutSetType
import com.gymfiik.app.domain.model.WorkoutTemplate
import com.gymfiik.app.domain.model.WorkoutTemplateExercise

/**
 * Entity ↔ domain mappers for workout data: fichas (templates) and
 * their exercise lines, and sessions with their exercises and logged
 * sets.
 *
 * Mapping is total and one-to-one; the nullable [templateId] on
 * sessions survives the round trip so free/ad-hoc workouts keep
 * working, and optional target/rpe fields map to the nullable domain
 * fields unchanged.
 */

fun WorkoutTemplateEntity.toDomain(): WorkoutTemplate = WorkoutTemplate(
    id = id,
    name = name,
    notes = notes,
    active = active,
    createdAt = createdAt,
    updatedAt = updatedAt,
    sortOrder = sortOrder,
    weekdayMask = weekdayMask
)

fun WorkoutTemplate.toEntity(): WorkoutTemplateEntity = WorkoutTemplateEntity(
    id = id,
    name = name,
    notes = notes,
    active = active,
    createdAt = createdAt,
    updatedAt = updatedAt,
    sortOrder = sortOrder,
    weekdayMask = weekdayMask
)

fun WorkoutSessionEntity.toDomain(): WorkoutSession = WorkoutSession(
    id = id,
    templateId = templateId,
    templateName = templateName,
    startedAt = startedAt,
    finishedAt = finishedAt,
    notes = notes,
    missedDayEpochDay = missedDayEpochDay,
)

fun WorkoutSession.toEntity(): WorkoutSessionEntity = WorkoutSessionEntity(
    id = id,
    templateId = templateId,
    templateName = templateName,
    startedAt = startedAt,
    finishedAt = finishedAt,
    notes = notes,
    missedDayEpochDay = missedDayEpochDay,
)

fun WorkoutTemplateExerciseEntity.toDomain(): WorkoutTemplateExercise =
    WorkoutTemplateExercise(
        id = id,
        templateId = templateId,
        exerciseId = exerciseId,
        orderIndex = orderIndex,
        targetSets = targetSets,
        targetRepsMin = targetRepsMin,
        targetRepsMax = targetRepsMax,
        restSeconds = restSeconds,
        notes = notes
    )

fun WorkoutTemplateExercise.toEntity(): WorkoutTemplateExerciseEntity =
    WorkoutTemplateExerciseEntity(
        id = id,
        templateId = templateId,
        exerciseId = exerciseId,
        orderIndex = orderIndex,
        targetSets = targetSets,
        targetRepsMin = targetRepsMin,
        targetRepsMax = targetRepsMax,
        restSeconds = restSeconds,
        notes = notes
    )

fun WorkoutSessionExerciseEntity.toDomain(): WorkoutSessionExercise =
    WorkoutSessionExercise(
        id = id,
        sessionId = sessionId,
        exerciseId = exerciseId,
        orderIndex = orderIndex
    )

fun WorkoutSessionExercise.toEntity(): WorkoutSessionExerciseEntity =
    WorkoutSessionExerciseEntity(
        id = id,
        sessionId = sessionId,
        exerciseId = exerciseId,
        orderIndex = orderIndex
    )

fun WorkoutSetEntity.toDomain(): WorkoutSet = WorkoutSet(
    id = id,
    sessionExerciseId = sessionExerciseId,
    setNumber = setNumber,
    reps = reps,
    weightKg = weightKg,
    rpe = rpe,
    notes = notes,
    completedAt = completedAt,
    setType = WorkoutSetType.fromStorage(setType),
)

fun WorkoutSet.toEntity(): WorkoutSetEntity = WorkoutSetEntity(
    id = id,
    sessionExerciseId = sessionExerciseId,
    setNumber = setNumber,
    reps = reps,
    weightKg = weightKg,
    rpe = rpe,
    notes = notes,
    completedAt = completedAt,
    setType = setType.name,
)
