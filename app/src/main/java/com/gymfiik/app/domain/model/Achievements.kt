package com.gymfiik.app.domain.model

import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToLong

/**
 * Marcos pessoais derivados do histórico: primeiro treino, recordes,
 * trocas de faixa e retornos. Nada é gravado em tabela própria — a
 * linha do tempo é recalculada das sessões/sets existentes.
 */
data class Achievement(
    val dateMillis: Long,
    val title: String,
    val detail: String,
)

/**
 * Marcos ordenados do mais recente para o mais antigo; cada sessão é
 * (startedAt, finishedAt, conjunto plano de séries). Recordes por
 * exercício são celebrados no resumo pós-treino — aqui ficam os marcos
 * de jornada (primeiro treino, níveis e retornos).
 */
internal fun buildAchievements(
    sessions: List<Triple<Long, Long?, List<WorkoutSet>>>,
): List<Achievement> {
    val achievements = mutableListOf<Achievement>()
    val finished = sessions.filter { it.second != null }.sortedBy { it.first }

    finished.firstOrNull()?.let { first ->
        achievements += Achievement(
            dateMillis = first.first,
            title = "Primeiro treino concluído",
            detail = "O começo da sua história no GymFiik.",
        )
    }

    // Trocas de faixa do ranking.
    var previousPoints = 0L
    var previousLevel = rankForPoints(0)
    finished.forEach { (startedAt, _, sets) ->
        val sessionXp = sets.sumOf { setPoints(it.weightKg, it.reps) }.roundToLong()
        val total = previousPoints + sessionXp
        val level = rankForPoints(total)
        if (level.index > previousLevel.index) {
            achievements += Achievement(
                dateMillis = startedAt,
                title = "Novo nível: ${level.label}",
                detail = "Medalha e moldura ${level.tier.label} desbloqueadas.",
            )
        }
        previousPoints = total
        previousLevel = level
    }

    // Retorno após pausa longa (>= 21 dias sem concluir).
    finished.zipWithNext().forEach { (prev, next) ->
        val gapMillis = next.first - (prev.second ?: prev.first)
        if (gapMillis >= 21L * 24 * 60 * 60 * 1000) {
            achievements += Achievement(
                dateMillis = next.first,
                title = "De volta aos treinos",
                detail = "Retorno forte após uma pausa — constância se reconstrói.",
            )
        }
    }

    return achievements.sortedByDescending { it.dateMillis }.distinctBy { it.title + it.dateMillis }
}

/** Resumo de um mês para a retrospectiva compartilhável. */
data class MonthlyRecap(
    val month: YearMonth,
    val sessions: Int,
    val activeDays: Int,
    val totalVolumeKg: Double,
    val totalSets: Int,
    val waterDaysOnGoal: Int,
    val tasksCompleted: Int,
    val currentRankLabel: String,
    val previousMonthSessions: Int,
)

/** Monta a retrospectiva de [month] a partir dos dados já gravados. */
internal fun buildMonthlyRecap(
    month: YearMonth,
    sessions: List<Triple<Long, Long?, List<WorkoutSet>>>,
    waterByDate: Map<LocalDate, Int>,
    waterGoalMl: Int,
    tasksCompletedInMonth: Int,
    currentPoints: Long,
): MonthlyRecap {
    val zone = java.time.ZoneId.systemDefault()
    fun dateOf(millis: Long): LocalDate =
        java.time.Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()

    fun inMonth(date: LocalDate): Boolean = YearMonth.from(date) == month

    val monthSessions = sessions.filter { (startedAt, finishedAt, _) ->
        finishedAt != null && inMonth(dateOf(startedAt))
    }
    val prevMonth = month.minusMonths(1)
    val prevCount = sessions.count { (startedAt, finishedAt, _) ->
        finishedAt != null && YearMonth.from(dateOf(startedAt)) == prevMonth
    }
    val waterDays = waterByDate.entries.count { (date, ml) -> inMonth(date) && ml >= waterGoalMl }
    val allSets = monthSessions.flatMap { it.third }
    val volume = allSets.sumOf { it.weightKg * it.reps * (1.0 + minOf(it.reps, 20) / 100.0) }

    return MonthlyRecap(
        month = month,
        sessions = monthSessions.size,
        activeDays = monthSessions.map { dateOf(it.first) }.distinct().size,
        totalVolumeKg = volume,
        totalSets = allSets.size,
        waterDaysOnGoal = waterDays,
        tasksCompleted = tasksCompletedInMonth,
        currentRankLabel = rankForPoints(currentPoints).label,
        previousMonthSessions = prevCount,
    )
}
