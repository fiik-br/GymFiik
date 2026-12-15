package com.gymfiik.app.domain.model

import java.time.DayOfWeek
import java.time.LocalDate

/** XP pago ao concluir uma tarefa diária (escolha da pessoa ao criar). */
const val DEFAULT_TASK_XP = 25
val TASK_XP_OPTIONS = listOf(10, 25, 50)

/**
 * Máximo de tarefas pagando XP por dia (calendário local da pessoa):
 * concluir além disso continua valendo o hábito, mas paga 0 XP até a
 * virada do dia, quando a contagem zera sozinha.
 */
const val MAX_XP_TASKS_PER_DAY = 5

/** XP de uma conclusão nova dado quantas já pagaram hoje. */
fun xpAwardForNewCompletion(paidCompletionsToday: Int, taskXp: Int): Int =
    if (paidCompletionsToday >= MAX_XP_TASKS_PER_DAY) 0 else taskXp

/**
 * Sequência de destaques da roleta de XP: ciclos pelas [optionCount]
 * opções terminando exatamente em [targetIndex] (pelo menos
 * [minSteps] paradas, para o giro ter tempo de acelerar/frear).
 */
fun xpRouletteSteps(
    targetIndex: Int,
    optionCount: Int = TASK_XP_OPTIONS.size,
    startIndex: Int = 0,
    minSteps: Int = 9,
): List<Int> {
    require(optionCount > 0) { "Sem opções para girar" }
    val target = targetIndex.mod(optionCount)
    val start = startIndex.mod(optionCount)
    val advance = (target - start).mod(optionCount)
    val totalSteps = minSteps + (advance - minSteps).mod(optionCount)
    return (1..totalSteps).map { step -> (start + step).mod(optionCount) }
}

/** Meta diária de água em mililitros. */
const val WATER_GOAL_ML = 2_000

/** Atalhos de registro rápido de água (ml). */
val WATER_PRESETS_ML = listOf(200, 250, 500)

/**
 * Tarefa diária criada pela pessoa (ex.: "tomar whey", "tomar
 * creatina"). [weekdayMask] usa a mesma bitmask das fichas: `0` =
 * todos os dias. Concluir no dia paga [xp] de ranking — pouco, para o
 * hábito valer sem acelerar a curva do passe.
 */
data class DailyTask(
    val id: Long = 0,
    val title: String,
    val weekdayMask: Int = 0,
    val xp: Int = DEFAULT_TASK_XP,
    val active: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
)

/** Verdadeiro quando a tarefa acontece em [day] (máscara vazia = todo dia). */
fun DailyTask.isScheduledOn(day: DayOfWeek): Boolean =
    weekdayMask == 0 || weekdayMask.hasWeekday(day)

/** Uma conclusão de tarefa num dia — única por (tarefa, dia). */
data class TaskCompletion(
    val id: Long = 0,
    val taskId: Long,
    val date: LocalDate,
    val xpAwarded: Int,
    val completedAt: Long = System.currentTimeMillis(),
)

/** Total de água (ml) registrado num dia. */
data class WaterLog(
    val id: Long = 0,
    val date: LocalDate,
    val ml: Int = 0,
)
