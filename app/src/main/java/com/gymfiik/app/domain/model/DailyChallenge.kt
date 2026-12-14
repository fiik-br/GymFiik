package com.gymfiik.app.domain.model

import java.time.LocalDate
import kotlin.math.roundToLong

/** Tipos de desafio pessoal oferecidos ao criar. */
enum class ChallengeType(val label: String) {
    SESSIONS("Treinos concluídos"),
    WATER_GOAL_DAYS("Dias batendo a meta de água"),
    TASKS("Tarefas concluídas"),
    VOLUME_KG("Volume treinado (kg)"),
}

val CHALLENGE_DURATION_OPTIONS = listOf(7, 14, 28)

/** Marcos pagos ao longo do caminho, em porcentagem do alvo. */
val CHALLENGE_MILESTONE_PERCENTS = listOf(25, 50, 75, 100)

fun challengeMilestoneXp(percent: Int): Int = when (percent) {
    25 -> 25
    50 -> 50
    75 -> 75
    100 -> 150
    else -> 0
}

/** Total de XP de um desafio concluído (25 + 50 + 75 + 150). */
val CHALLENGE_TOTAL_XP: Int = CHALLENGE_MILESTONE_PERCENTS.sumOf(::challengeMilestoneXp)

/** Sugestões de alvo por tipo (a tela filtra pelo período escolhido). */
fun challengeTargetOptions(type: ChallengeType): List<Int> = when (type) {
    ChallengeType.SESSIONS -> listOf(3, 5, 8, 10)
    ChallengeType.WATER_GOAL_DAYS -> listOf(3, 5, 7, 10)
    ChallengeType.TASKS -> listOf(5, 10, 20, 30)
    ChallengeType.VOLUME_KG -> listOf(10_000, 25_000, 50_000, 100_000)
}

/**
 * Desafio pessoal criado pela pessoa: vale por [durationDays] a partir
 * de [startDate]. O progresso é derivado do histórico (sessões, água,
 * tarefas e volume) — nada de contador paralelo para dessincronizar.
 */
data class DailyChallenge(
    val id: Long = 0,
    val title: String,
    val type: ChallengeType,
    val target: Int,
    val durationDays: Int,
    val startDate: LocalDate,
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null,
    val claimedAt: Long? = null,
) {
    /** Primeiro dia fora do desafio (intervalo [startDate, endDate)). */
    val endDate: LocalDate get() = startDate.plusDays(durationDays.toLong())

    fun isActiveOn(date: LocalDate): Boolean = !date.isBefore(startDate) && date.isBefore(endDate)

    fun daysRemaining(on: LocalDate): Int =
        if (on.isBefore(startDate)) durationDays
        else (endDate.toEpochDay() - on.toEpochDay()).toInt().coerceAtLeast(0)
}

/** Um marco pago do desafio (25/50/75/100%). */
data class ChallengeMilestone(
    val id: Long = 0,
    val challengeId: Long,
    val percent: Int,
    val xpAwarded: Int,
    val claimedAt: Long = System.currentTimeMillis(),
)

data class ChallengeProgress(
    val challenge: DailyChallenge,
    val current: Long,
    val percent: Int,
) {
    val completed: Boolean get() = percent >= 100
}

private fun LocalDate.inRangeFrom(start: LocalDate, endExclusive: LocalDate): Boolean =
    !isBefore(start) && isBefore(endExclusive)

/**
 * Valor atual do desafio a partir do histórico já gravado.
 * [sessions] traz (startedAt, finishedAt); [volumePoints] são os sets
 * de sessões concluídas (startedAt em millis).
 */
internal fun challengeCurrentValue(
    challenge: DailyChallenge,
    sessions: List<Pair<Long, Long?>>,
    volumePoints: List<SessionVolumePoint>,
    waterByDate: Map<LocalDate, Int>,
    taskCompletionDates: List<LocalDate>,
    zone: java.time.ZoneId = java.time.ZoneId.systemDefault(),
): Long {
    fun dateOf(millis: Long): LocalDate =
        java.time.Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()
    val start = challenge.startDate
    val end = challenge.endDate
    return when (challenge.type) {
        ChallengeType.SESSIONS -> sessions.count { (startedAt, finishedAt) ->
            finishedAt != null && dateOf(startedAt).inRangeFrom(start, end)
        }.toLong()
        ChallengeType.WATER_GOAL_DAYS -> waterByDate.entries.count { (date, ml) ->
            date.inRangeFrom(start, end) && ml >= WATER_GOAL_ML
        }.toLong()
        ChallengeType.TASKS -> taskCompletionDates.count { it.inRangeFrom(start, end) }.toLong()
        ChallengeType.VOLUME_KG -> volumePoints
            .filter { dateOf(it.startedAt).inRangeFrom(start, end) }
            .sumOf { it.weightKg * it.reps * (1.0 + minOf(it.reps, 20) / 100.0) }
            .roundToLong()
    }
}

internal fun challengeProgress(
    challenge: DailyChallenge,
    sessions: List<Pair<Long, Long?>>,
    volumePoints: List<SessionVolumePoint>,
    waterByDate: Map<LocalDate, Int>,
    taskCompletionDates: List<LocalDate>,
): ChallengeProgress {
    val current = challengeCurrentValue(
        challenge = challenge,
        sessions = sessions,
        volumePoints = volumePoints,
        waterByDate = waterByDate,
        taskCompletionDates = taskCompletionDates,
    )
    val percent = if (challenge.target <= 0) {
        0
    } else {
        ((current * 100) / challenge.target).toInt().coerceIn(0, 100)
    }
    return ChallengeProgress(challenge = challenge, current = current, percent = percent)
}

/** Marcos já alcançados neste progresso (25/50/75/100%). */
internal fun reachedMilestones(progress: ChallengeProgress): List<Int> =
    CHALLENGE_MILESTONE_PERCENTS.filter { progress.percent >= it }
