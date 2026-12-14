package com.gymfiik.app.domain.model

import java.time.LocalDate

/**
 * Sequência semanal amigável: conta **semanas** que bateram a meta de
 * sessões, nunca dias corridos. Uma semana perdida só derruba a
 * sequência quando não há congelamento disponível — e congelamentos
 * são ganhos com gestos de cuidado (meta de água, tarefas ou a própria
 * meta semanal), no máximo 2 guardados.
 */
data class WeeklyStreakState(
    val weeksInStreak: Int = 0,
    val bestWeeks: Int = 0,
    val freezesAvailable: Int = 0,
    val currentWeekSessions: Int = 0,
    val currentWeekGoalMet: Boolean = false,
    /** A semana passada só se manteve por congelamento (mensagem positiva). */
    val lastMissedWeekProtected: Boolean = false,
)

const val MAX_FREEZES = 2

/** Semana (segunda-feira) de uma data. */
internal fun weekStartOf(date: LocalDate): LocalDate = weekStart(date)

private fun weeksBetween(first: LocalDate, lastInclusive: LocalDate): List<LocalDate> {
    val weeks = mutableListOf<LocalDate>()
    var cursor = first
    while (!cursor.isAfter(lastInclusive)) {
        weeks += cursor
        cursor = cursor.plusDays(7)
    }
    return weeks
}

/**
 * Calcula a sequência a partir das datas das sessões concluídas.
 * [waterGoalDates] são os dias em que a meta de água foi batida e
 * [taskDates] as datas de tarefas concluídas (gesto que gera
 * congelamento: meta de água no dia ou 3+ tarefas na semana).
 */
internal fun calculateWeeklyStreak(
    finishedSessionDates: List<LocalDate>,
    weeklyGoal: Int,
    today: LocalDate,
    waterGoalDates: Set<LocalDate> = emptySet(),
    taskDates: List<LocalDate> = emptyList(),
    chestWeeks: Set<LocalDate> = emptySet(),
): WeeklyStreakState {
    val goal = weeklyGoal.coerceAtLeast(1)
    val currentWeek = weekStartOf(today)
    if (finishedSessionDates.isEmpty()) {
        return WeeklyStreakState(currentWeekGoalMet = false)
    }
    val firstWeek = weekStartOf(finishedSessionDates.min())
    val counts = finishedSessionDates.groupingBy { weekStartOf(it) }.eachCount()
    val waterByWeek = waterGoalDates.groupingBy { weekStartOf(it) }.eachCount()
    val tasksByWeek = taskDates.groupingBy { weekStartOf(it) }.eachCount()

    var streak = 0
    var best = 0
    var freezes = 0
    var currentSessions = 0
    var lastProtected = false

    weeksBetween(firstWeek, currentWeek).forEach { week ->
        val sessions = counts[week] ?: 0
        val met = sessions >= goal
        val earnedFreeze = met ||
            (waterByWeek[week] ?: 0) >= 1 ||
            (tasksByWeek[week] ?: 0) >= 3 ||
            week in chestWeeks
        if (met) {
            streak++
            best = maxOf(best, streak)
            lastProtected = false
        } else if (week == currentWeek) {
            // Semana atual ainda em andamento: não zera nem consome,
            // e o aviso de proteção se refere à última falha encerrada.
        } else if (streak > 0 && freezes > 0) {
            freezes--
            lastProtected = true
        } else {
            streak = 0
            lastProtected = false
        }
        if (earnedFreeze) {
            freezes = minOf(MAX_FREEZES, freezes + 1)
        }
        if (week == currentWeek) {
            currentSessions = sessions
        }
    }

    return WeeklyStreakState(
        weeksInStreak = streak,
        bestWeeks = best,
        freezesAvailable = freezes,
        currentWeekSessions = currentSessions,
        currentWeekGoalMet = currentSessions >= goal,
        lastMissedWeekProtected = lastProtected,
    )
}
