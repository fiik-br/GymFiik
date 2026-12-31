package com.gymfiik.app.domain.model

import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.math.roundToLong

/**
 * Resumo comemorativo de uma sessão concluída: o que a pessoa acabou de
 * ganhar e onde isso a coloca no ranking/missão semanal. Tudo derivado
 * de dados já registrados — nenhuma conta paralela de XP.
 */
data class WorkoutSummary(
    val durationMillis: Long,
    val volumeKg: Double,
    val setCount: Int,
    val xpEarned: Long,
    val previousRank: RankingLevel,
    val newRank: RankingLevel,
    val leveledUp: Boolean,
    val pointsToNextLevel: Long?,
    val helpedWeeklyGoal: Boolean,
    val personalRecordExercises: List<String>,
    val totalPointsAfter: Long = 0L,
) {
    val levelUpMessage: String? get() =
        if (leveledUp) "Novo nível: ${newRank.label}!" else null
}

/**
 * A set/load counts as a personal record only when it beats a positive
 * previous best. Ties and bodyweight sets never produce a record.
 */
internal fun isPersonalRecord(bestToday: Double?, previousBest: Double?): Boolean =
    bestToday != null && bestToday > 0.0 && bestToday > (previousBest ?: 0.0)

private fun grossVolumeKg(sets: List<WorkoutSet>): Double =
    sets.sumOf { it.weightKg * it.reps * (1.0 + minOf(it.reps, 20) / 100.0) }

private fun setsXp(sets: List<WorkoutSet>): Long =
    sets.sumOf { setPoints(it.weightKg, it.reps) }.roundToLong()

/**
 * Monta o resumo da sessão recém-concluída.
 *
 * @param previousTotalPoints total do ranking antes desta sessão.
 * @param previousBestByExercise melhor carga histórica por exercício
 *        (sessões anteriores); empate não conta como recorde.
 */
internal fun buildWorkoutSummary(
    startedAt: Long,
    finishedAt: Long,
    exercises: List<Pair<String, List<WorkoutSet>>>,
    previousTotalPoints: Long,
    previousBestByExercise: Map<Long, Double>,
    exerciseIds: Map<String, Long>,
    weeklySessionsBefore: Int,
    weeklyGoal: Int,
    includeWarmups: Boolean = false,
): WorkoutSummary {
    val allSets = exercises.flatMap { it.second }
    fun counted(sets: List<WorkoutSet>): List<WorkoutSet> =
        if (includeWarmups) sets else sets.filterNot { it.setType == WorkoutSetType.WARMUP }

    val countedSets = counted(allSets)
    val xp = setsXp(countedSets)
    val before = rankForPoints(previousTotalPoints)
    val after = rankForPoints(previousTotalPoints + xp)
    val records = exercises.mapNotNull { (name, sets) ->
        val id = exerciseIds[name] ?: return@mapNotNull null
        val bestToday = counted(sets).maxOfOrNull { it.weightKg } ?: return@mapNotNull null
        if (isPersonalRecord(bestToday, previousBestByExercise[id])) name else null
    }
    val helpedGoal = weeklySessionsBefore < weeklyGoal && allSets.isNotEmpty()
    return WorkoutSummary(
        durationMillis = (finishedAt - startedAt).coerceAtLeast(0L),
        volumeKg = grossVolumeKg(countedSets),
        setCount = countedSets.size,
        xpEarned = xp,
        previousRank = before,
        newRank = after,
        leveledUp = after.index > before.index,
        pointsToNextLevel = rankingProgress(previousTotalPoints + xp).pointsToNext,
        helpedWeeklyGoal = helpedGoal,
        personalRecordExercises = records,
        totalPointsAfter = previousTotalPoints + xp,
    )
}

/** Segunda-feira da semana (segunda = início da missão semanal). */
internal fun weekStart(date: LocalDate): LocalDate {
    val day = date.dayOfWeek
    return if (day == DayOfWeek.MONDAY) date else date.minusDays((day.value - 1).toLong())
}

/** Quantas sessões concluídas caem na semana de [today]. */
internal fun countSessionsThisWeek(startedAts: List<Long>, today: LocalDate): Int {
    val start = weekStart(today)
    val end = start.plusDays(7)
    return startedAts.count { millis ->
        val date = java.time.Instant.ofEpochMilli(millis)
            .atZone(java.time.ZoneId.systemDefault()).toLocalDate()
        !date.isBefore(start) && date.isBefore(end)
    }
}
