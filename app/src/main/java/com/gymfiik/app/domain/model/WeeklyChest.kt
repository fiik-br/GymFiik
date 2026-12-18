package com.gymfiik.app.domain.model

import java.time.LocalDate

/**
 * Estágios do companheiro evolutivo. O XP acumulado (tarefas, marcos de
 * desafio e baús) é o combustível; [minBestWeeks] continua como piso
 * histórico para ninguém perder o estágio que já ganhou.
 */
enum class CompanionStage(val label: String, val minBestWeeks: Int, val minTotalXp: Int) {
    SEED("Semente", 0, 0),
    SPROUT("Broto", 1, 250),
    FLAME("Chama", 3, 750),
    BLAZE("Labareda", 6, 2_000),
    LEGEND("Lenda Viva", 10, 5_000),
}

fun companionStageFor(bestWeeks: Int): CompanionStage =
    CompanionStage.entries.last { bestWeeks >= it.minBestWeeks }

fun companionStageForXp(totalXp: Int): CompanionStage =
    CompanionStage.entries.last { totalXp >= it.minTotalXp }

fun companionAccessoryFor(bestWeeks: Int): String? = when {
    bestWeeks >= 10 -> "Coroa"
    bestWeeks >= 6 -> "Boné"
    bestWeeks >= 3 -> "Folha"
    else -> null
}

fun companionAccessoryForXp(totalXp: Int): String? = when {
    totalXp >= 5_000 -> "Coroa"
    totalXp >= 2_000 -> "Boné"
    totalXp >= 750 -> "Folha"
    else -> null
}

/** Fração 0..1 percorrida dentro do estágio atual (cresce no lugar). */
fun companionGrowthWithin(value: Int, minCurrent: Int, minNext: Int?): Float {
    if (minNext == null) return 1f
    val span = (minNext - minCurrent).coerceAtLeast(1)
    return ((value - minCurrent).toFloat() / span).coerceIn(0f, 1f)
}

/** Estado visual completo do companheiro: estágio, acessório e crescimento. */
data class CompanionEvolution(
    val stage: CompanionStage,
    val accessory: String?,
    val growth: Float,
)

/**
 * O XP é o combustível da evolução; o estágio nunca fica abaixo do que
 * a sequência semanal já conquistou — atualizar o app não tira do pet
 * o tamanho que ele ganhou.
 */
fun companionEvolution(totalXp: Int, bestWeeks: Int): CompanionEvolution {
    val xpStage = companionStageForXp(totalXp)
    val weekStage = companionStageFor(bestWeeks)
    return if (xpStage.ordinal >= weekStage.ordinal) {
        val next = CompanionStage.entries.firstOrNull { it.ordinal == xpStage.ordinal + 1 }
        CompanionEvolution(
            stage = xpStage,
            accessory = companionAccessoryForXp(totalXp),
            growth = companionGrowthWithin(totalXp, xpStage.minTotalXp, next?.minTotalXp),
        )
    } else {
        val next = CompanionStage.entries.firstOrNull { it.ordinal == weekStage.ordinal + 1 }
        CompanionEvolution(
            stage = weekStage,
            accessory = companionAccessoryFor(bestWeeks),
            growth = companionGrowthWithin(bestWeeks, weekStage.minBestWeeks, next?.minBestWeeks),
        )
    }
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
