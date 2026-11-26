package com.gymfiik.app.domain.model

import kotlin.math.pow
import kotlin.math.roundToLong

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

internal fun rankingThreshold(index: Int): Long {
    require(index in 0 until LEVEL_COUNT) { "Nível inválido: $index" }
    if (index == 0) return 0
    return (2000.0 * 1.35.pow((index - 1).toDouble())).roundToLong()
}

internal fun setPoints(weightKg: Double, reps: Int): Double =
    if (weightKg <= 0.0 || reps <= 0) {
        0.0
    } else {
        weightKg * reps * (1.0 + minOf(reps, 20) / 100.0)
    }

internal fun rankForPoints(points: Long): RankingLevel {
    val safePoints = points.coerceAtLeast(0)
    val index = (0 until LEVEL_COUNT).last { safePoints >= rankingThreshold(it) }
    return RankingLevel(index)
}

internal fun rankingProgress(points: Long): RankingProgress {
    val current = rankForPoints(points)
    val next = RankingLevel(current.index + 1).takeIf { it.index < LEVEL_COUNT }
    return RankingProgress(
        current = current,
        totalPoints = points.coerceAtLeast(0),
        next = next,
        pointsToNext = next?.let { it.threshold - points.coerceAtLeast(0) },
        fraction = if (next == null) {
            1f
        } else {
            val span = next.threshold - current.threshold
            ((points.coerceAtLeast(0) - current.threshold).toFloat() / span).coerceIn(0f, 1f)
        },
    )
}
