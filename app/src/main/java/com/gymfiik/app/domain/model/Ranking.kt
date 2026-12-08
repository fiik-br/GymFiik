package com.gymfiik.app.domain.model

private const val LEVEL_COUNT = 25
private val DIVISIONS = listOf("I", "II", "III", "IV", "V")

enum class RankTier(val label: String) {
    BRONZE("Bronze"),
    PRATA("Prata"),
    OURO("Ouro"),
    PLATINA("Platina"),
    DIAMANTE("Diamante"),
}

data class RankingLevel(val index: Int) {
    val tier: RankTier get() = RankTier.entries[index / 5]
    val division: Int get() = index % 5 + 1
    val label: String get() = "${tier.label} ${DIVISIONS[index % 5]}"
    val threshold: Long get() = rankingThreshold(index)
}

data class RankingProgress(
    val current: RankingLevel,
    val totalPoints: Long,
    val next: RankingLevel?,
    val pointsToNext: Long?,
    val fraction: Float,
)

/**
 * Limiares da curva longa do passe: do Bronze I ao Diamante V são
 * ~497 mil pontos — na casa de centenas de sessões consistentes para
 * quem treina regularmente, sem virar maratona para quem treina leve.
 * Os saltos crescem por divisão para o fim de cada faixa valer mais.
 */
private val RANKING_THRESHOLDS: List<Long> = listOf(
    // Bronze I..V
    0, 2_500, 5_500, 9_000, 13_500,
    // Prata I..V
    19_000, 25_500, 33_000, 42_000, 52_000,
    // Ouro I..V
    64_000, 78_000, 94_000, 112_000, 132_000,
    // Platina I..V
    155_000, 181_000, 210_000, 242_000, 277_000,
    // Diamante I..V
    315_000, 356_000, 400_000, 447_000, 497_000,
)

internal fun rankingThreshold(index: Int): Long {
    require(index in 0 until LEVEL_COUNT) { "Nível inválido: $index" }
    return RANKING_THRESHOLDS[index]
}

/** Recompensa visual de cada nível do passe (só cosmética, sem moeda). */
data class RankingReward(
    val level: RankingLevel,
    val medal: String,
    val perk: String,
)

private fun tierMedal(tier: RankTier): Pair<String, String> = when (tier) {
    RankTier.BRONZE -> "Medalha de Bronze" to "Selo bronze no perfil"
    RankTier.PRATA -> "Medalha de Prata" to "Moldura prateada do avatar"
    RankTier.OURO -> "Medalha de Ouro" to "Brilho dourado no cartão do ranking"
    RankTier.PLATINA -> "Medalha de Platina" to "Moldura platina do avatar"
    RankTier.DIAMANTE -> "Medalha de Diamante" to "Moldura diamante do avatar"
}

/** Os 25 níveis do passe, do primeiro ao último. */
fun rankingRewards(): List<RankingReward> = (0 until LEVEL_COUNT).map { index ->
    val level = RankingLevel(index)
    val (medal, perk) = tierMedal(level.tier)
    RankingReward(level = level, medal = medal, perk = perk)
}

/**
 * Pontos de uma série: 10% de `carga × reps`, com bônus de até +20%
 * conforme as repetições. Uma sessão típica (milhares de kg×reps)
 * rende na casa de mil pontos — o primeiro nível leva algumas
 * sessões, e o topo do passe é conquista de constância, não de um mês.
 */
internal fun setPoints(weightKg: Double, reps: Int): Double {
    if (weightKg <= 0.0 || reps <= 0) return 0.0
    val volume = weightKg * reps * (1.0 + minOf(reps, 20) / 100.0)
    return volume * 0.1
}

internal fun rankForPoints(points: Long): RankingLevel {
    val safePoints = points.coerceAtLeast(0)
    val index = (0 until LEVEL_COUNT).last { safePoints >= rankingThreshold(it) }
    return RankingLevel(index)
}

internal fun rankingProgress(points: Long): RankingProgress {
    val current = rankForPoints(points)
    val next = RankingLevel(current.index + 1).takeIf { it.index < LEVEL_COUNT }
    val total = points.coerceAtLeast(0)
    return RankingProgress(
        current = current,
        totalPoints = total,
        next = next,
        pointsToNext = next?.let { it.threshold - total },
        fraction = if (next == null) {
            1f
        } else {
            val span = next.threshold - current.threshold
            ((total - current.threshold).toFloat() / span).coerceIn(0f, 1f)
        },
    )
}
