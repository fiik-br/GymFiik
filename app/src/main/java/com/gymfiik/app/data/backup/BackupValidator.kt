package com.gymfiik.app.data.backup

import com.gymfiik.app.domain.model.validateExerciseInput
import com.gymfiik.app.domain.model.validateNotes
import com.gymfiik.app.domain.model.validateTemplateExerciseTargets
import com.gymfiik.app.domain.model.validateWorkoutSetNumbers
import com.gymfiik.app.domain.model.CHALLENGE_MILESTONE_PERCENTS
import com.gymfiik.app.domain.model.TASK_XP_OPTIONS
import com.gymfiik.app.domain.model.WorkoutSetType
import com.gymfiik.app.domain.model.challengeMilestoneXp
import com.gymfiik.app.domain.model.validateWorkoutTemplateInput
import com.gymfiik.app.repository.validateBodyMetricEntry
import java.time.LocalDate
import java.util.Base64

/**
 * Semantic boundary of a decrypted backup. Authentication by GCM proves that
 * the bytes match the password; it does not make their contents safe to import.
 * All failures are deliberately generic so parser/validation messages cannot
 * carry decrypted health data or photo paths into logs.
 */
fun validateBackupPayload(payload: BackupPayload): BackupPayload {
    requireBackup(payload.version == 1)
    requireBackup(payload.exportedAt >= 0)

    val exerciseIds = requirePositiveUniqueIds(payload.exercises) { it.id }
    val templateIds = requirePositiveUniqueIds(payload.templates) { it.id }
    requirePositiveUniqueIds(payload.templateExercises) { it.id }
    val sessionIds = requirePositiveUniqueIds(payload.sessions) { it.id }
    val sessionExerciseIds = requirePositiveUniqueIds(payload.sessionExercises) { it.id }
    requirePositiveUniqueIds(payload.sets) { it.id }
    requirePositiveUniqueIds(payload.metrics) { it.id }
    val dailyTaskIds = requirePositiveUniqueIds(payload.dailyTasks) { it.id }
    requirePositiveUniqueIds(payload.taskCompletions) { it.id }
    requirePositiveUniqueIds(payload.waterLogs) { it.id }
    val challengeIds = requirePositiveUniqueIds(payload.challenges) { it.id }
    requirePositiveUniqueIds(payload.challengeMilestones) { it.id }
    requirePositiveUniqueIds(payload.weeklyChests) { it.id }

    payload.exercises.forEach { exercise ->
        requireValid(validateExerciseInput(
            exercise.name,
            exercise.notes,
            exercise.primaryMuscleGroup,
            exercise.equipment,
        ))
        requireBackup(exercise.createdAt >= 0)
    }
    payload.templates.forEach { template ->
        requireValid(validateWorkoutTemplateInput(template.name, template.notes))
        requireBackup(template.createdAt >= 0 && template.updatedAt >= 0)
    }
    payload.templateExercises.forEach { line ->
        requireBackup(line.templateId in templateIds && line.exerciseId in exerciseIds)
        requireBackup(line.orderIndex >= 0)
        requireValid(validateTemplateExerciseTargets(
            line.targetSets,
            line.targetRepsMin,
            line.targetRepsMax,
            line.restSeconds,
        ))
        requireValid(validateNotes(line.notes, "Observações do exercício"))
    }
    requireUniqueValuesPerParent(payload.templateExercises, { it.templateId }, { it.orderIndex })

    payload.sessions.forEach { session ->
        requireBackup(session.templateId == null || session.templateId in templateIds)
        session.templateName?.let { requireValid(validateWorkoutTemplateInput(it, null)) }
        requireBackup(session.startedAt >= 0)
        requireBackup(session.finishedAt == null || session.finishedAt >= session.startedAt)
        session.missedDayEpochDay?.let { epochDay ->
            requireBackup(epochDay in LocalDate.MIN.toEpochDay()..LocalDate.MAX.toEpochDay())
        }
        requireValid(validateNotes(session.notes, "Observações do treino"))
    }
    payload.sessionExercises.forEach { line ->
        requireBackup(line.sessionId in sessionIds && line.exerciseId in exerciseIds)
        requireBackup(line.orderIndex >= 0)
    }
    requireUniqueValuesPerParent(payload.sessionExercises, { it.sessionId }, { it.orderIndex })

    payload.sets.forEach { set ->
        requireBackup(set.sessionExerciseId in sessionExerciseIds)
        requireBackup(set.setNumber > 0 && set.reps > 0 && set.completedAt >= 0)
        requireBackup(set.setType in WorkoutSetType.entries)
        requireValid(validateWorkoutSetNumbers(set.weightKg, set.rpe))
        requireValid(validateNotes(set.notes, "Observações da série"))
    }
    requireUniqueValuesPerParent(payload.sets, { it.sessionExerciseId }, { it.setNumber })

    payload.metrics.forEach { metric -> requireValid(validateBodyMetricEntry(metric)) }

    payload.dailyTasks.forEach { task ->
        requireBackup(task.title.isNotBlank() && task.title.length <= 80)
        requireBackup(task.xp in TASK_XP_OPTIONS)
        requireBackup(task.weekdayMask in 0..0x7F)
        requireBackup(task.createdAt >= 0)
    }
    payload.taskCompletions.forEach { completion ->
        requireBackup(completion.taskId in dailyTaskIds)
        requireBackup(completion.xpAwarded in TASK_XP_OPTIONS)
        requireBackup(completion.completedAt >= 0)
    }
    requireUniqueValuesPerParent(
        payload.taskCompletions,
        { it.taskId },
        { it.date.toEpochDay().toInt() },
    )
    payload.waterLogs.forEach { log ->
        requireBackup(log.ml >= 0)
    }
    val waterDates = payload.waterLogs.map { it.date }
    requireBackup(waterDates.size == waterDates.distinct().size)

    payload.challenges.forEach { challenge ->
        requireBackup(challenge.title.isNotBlank() && challenge.title.length <= 80)
        requireBackup(challenge.target > 0)
        requireBackup(challenge.durationDays in listOf(7, 14, 28))
        requireBackup(challenge.createdAt >= 0)
    }
    payload.challengeMilestones.forEach { milestone ->
        requireBackup(milestone.challengeId in challengeIds)
        requireBackup(milestone.percent in CHALLENGE_MILESTONE_PERCENTS)
        requireBackup(milestone.xpAwarded == challengeMilestoneXp(milestone.percent))
        requireBackup(milestone.claimedAt >= 0)
    }
    requireUniqueValuesPerParent(
        payload.challengeMilestones,
        { it.challengeId },
        { it.percent },
    )
    payload.weeklyChests.forEach { chest ->
        requireBackup(chest.rewardXp >= 0 && chest.openedAt >= 0)
    }
    val chestWeeks = payload.weeklyChests.map { it.weekStart }
    requireBackup(chestWeeks.size == chestWeeks.distinct().size)

    val referencedPhotoPaths = payload.exercises.mapNotNull { it.photoUri }.toSet()
    val photoPaths = payload.photos.map { it.originalPath }
    requireBackup(referencedPhotoPaths.all { it.isNotBlank() })
    requireBackup(photoPaths.size == photoPaths.distinct().size)
    requireBackup(photoPaths.toSet() == referencedPhotoPaths)
    payload.photos.forEach { photo ->
        try {
            Base64.getDecoder().decode(photo.base64)
        } catch (_: IllegalArgumentException) {
            throw CorruptBackupException("Conteúdo do backup inválido")
        }
    }
    payload.profile?.let { profile ->
        listOfNotNull(profile.photo, profile.banner).forEach { image ->
            try {
                Base64.getDecoder().decode(image.base64)
            } catch (_: IllegalArgumentException) {
                throw CorruptBackupException("Conteúdo do backup inválido")
            }
        }
    }

    return payload
}

private inline fun <T> requirePositiveUniqueIds(items: List<T>, id: (T) -> Long): Set<Long> {
    val ids = items.map(id)
    requireBackup(ids.all { it > 0 })
    requireBackup(ids.size == ids.distinct().size)
    return ids.toSet()
}

private inline fun <T, P> requireUniqueValuesPerParent(
    items: List<T>,
    parent: (T) -> P,
    value: (T) -> Int,
) {
    val pairs = items.map { parent(it) to value(it) }
    requireBackup(pairs.size == pairs.distinct().size)
}

private fun requireValid(result: com.gymfiik.app.domain.model.ValidationResult) {
    requireBackup(result.valid)
}

private fun requireBackup(condition: Boolean) {
    if (!condition) throw CorruptBackupException("Conteúdo do backup inválido")
}
