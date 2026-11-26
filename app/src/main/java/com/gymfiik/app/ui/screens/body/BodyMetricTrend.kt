package com.gymfiik.app.ui.screens.body

import com.gymfiik.app.domain.model.BodyMetricEntry
import java.time.LocalDate

enum class BodyMetricKind(
    val label: String,
    val unit: String,
    val read: (BodyMetricEntry) -> Double?,
) {
    WEIGHT("Peso", "kg", { it.weightKg }),
    BODY_FAT("Gordura", "%", { it.bodyFatPercent }),
    CHEST("Peito", "cm", { it.chestCm }),
    WAIST("Cintura", "cm", { it.waistCm }),
    HIP("Quadril", "cm", { it.hipCm }),
    LEFT_ARM("Braço E", "cm", { it.leftArmCm }),
    RIGHT_ARM("Braço D", "cm", { it.rightArmCm }),
    LEFT_THIGH("Coxa E", "cm", { it.leftThighCm }),
    RIGHT_THIGH("Coxa D", "cm", { it.rightThighCm }),
}

data class BodyMetricPoint(
    val id: Long,
    val date: LocalDate,
    val value: Double,
)

data class BodyMetricTrend(
    val points: List<BodyMetricPoint>,
    val delta: Double,
)

internal fun availableBodyMetricKinds(entries: List<BodyMetricEntry>): List<BodyMetricKind> =
    BodyMetricKind.entries.filter { kind -> entries.any { kind.read(it) != null } }

internal fun bodyMetricTrend(
    entries: List<BodyMetricEntry>,
    kind: BodyMetricKind,
): BodyMetricTrend {
    val points = entries.mapNotNull { entry ->
        kind.read(entry)?.let { value -> BodyMetricPoint(entry.id, entry.date, value) }
    }.sortedWith(compareBy<BodyMetricPoint> { it.date }.thenBy { it.id })
    val delta = if (points.isEmpty()) 0.0 else points.last().value - points.first().value
    return BodyMetricTrend(points, delta)
}
