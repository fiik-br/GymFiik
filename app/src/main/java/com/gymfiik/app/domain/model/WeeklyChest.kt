package com.gymfiik.app.domain.model

import java.time.LocalDate

/** Estágios do companheiro evolutivo, pela melhor sequência de semanas. */
enum class CompanionStage(val label: String, val minBestWeeks: Int) {
    SEED("Semente", 0),
    SPROUT("Broto", 1),
    FLAME("Chama", 3),
    BLAZE("Labareda", 6),
    LEGEND("Lenda Viva", 10),
}

fun companionStageFor(bestWeeks: Int): CompanionStage =
    CompanionStage.entries.last { bestWeeks >= it.minBestWeeks }

fun companionAccessoryFor(bestWeeks: Int): String? = when {
    bestWeeks >= 10 -> "Coroa"
    bestWeeks >= 6 -> "Boné"
    bestWeeks >= 3 -> "Folha"
    else -> null
}

/** Recompensa do baú da semana atual (determinística por semana). */
data class WeeklyChestReward(
    val label: String,
    val xp: Int,
)

private val WEEKLY_CHEST_REWARDS = listOf(
    WeeklyChestReward("Baú de Bronze", 25),
    WeeklyChestReward("Baú de Prata", 50),
    WeeklyChestReward("Baú de Ouro", 100),
)

/** O baú abre uma vez por semana; a recompensa varia pela semana. */
internal fun weeklyChestRewardForWeek(weekStart: LocalDate): WeeklyChestReward {
    val index = Math.floorMod(weekStart.toEpochDay() * 31 + 17, WEEKLY_CHEST_REWARDS.size.toLong()).toInt()
    return WEEKLY_CHEST_REWARDS[index]
}

/** Baú já aberto na semana (persistido pelo repositório). */
data class WeeklyChest(
    val id: Long = 0,
    val weekStart: LocalDate,
    val rewardLabel: String,
    val rewardXp: Int,
    val openedAt: Long = System.currentTimeMillis(),
)
