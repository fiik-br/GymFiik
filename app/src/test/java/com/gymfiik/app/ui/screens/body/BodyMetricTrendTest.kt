package com.gymfiik.app.ui.screens.body

import com.gymfiik.app.domain.model.BodyMetricEntry
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class BodyMetricTrendTest {

    @Test
    fun weightTrendIgnoresNullsAndSortsByDateThenId() {
        val entries = listOf(
            metric(id = 1, date = "2026-11-02", weightKg = 80.0),
            metric(id = 2, date = "2026-11-01", weightKg = null),
            metric(id = 3, date = "2026-11-01", weightKg = 79.0),
        )

        val trend = bodyMetricTrend(entries, BodyMetricKind.WEIGHT)

        assertEquals(listOf(79.0, 80.0), trend.points.map { it.value })
        assertEquals(1.0, trend.delta, 0.0001)
    }

    @Test
    fun sameDayUsesIdAsStableOrder() {
        val entries = listOf(
            metric(id = 9, date = "2026-11-01", weightKg = 81.0),
            metric(id = 4, date = "2026-11-01", weightKg = 80.0),
        )

        val trend = bodyMetricTrend(entries, BodyMetricKind.WEIGHT)

        assertEquals(listOf(4L, 9L), trend.points.map { it.id })
        assertEquals(1.0, trend.delta, 0.0001)
    }

    @Test
    fun availableKindsExcludeMetricsNeverRecorded() {
        val kinds = availableBodyMetricKinds(listOf(metric(id = 1, weightKg = 80.0)))

        assertEquals(listOf(BodyMetricKind.WEIGHT), kinds)
    }

    @Test
    fun everySupportedMeasureIsAvailableAndKeepsItsUnit() {
        val entry = metric(
            id = 1,
            weightKg = 80.0,
            bodyFatPercent = 18.0,
            chestCm = 100.0,
            waistCm = 82.0,
            hipCm = 96.0,
            leftArmCm = 32.0,
            rightArmCm = 32.5,
            leftThighCm = 55.0,
            rightThighCm = 55.5,
        )

        val kinds = availableBodyMetricKinds(listOf(entry))

        assertEquals(9, kinds.size)
        assertEquals("kg", BodyMetricKind.WEIGHT.unit)
        assertEquals("%", BodyMetricKind.BODY_FAT.unit)
        assertEquals("cm", BodyMetricKind.LEFT_ARM.unit)
        assertEquals(32.0, BodyMetricKind.LEFT_ARM.read(entry)!!, 0.0001)
        assertEquals(32.5, BodyMetricKind.RIGHT_ARM.read(entry)!!, 0.0001)
    }

    @Test
    fun constantSeriesHasZeroDelta() {
        val entries = listOf(
            metric(id = 1, date = "2026-11-01", weightKg = 80.0),
            metric(id = 2, date = "2026-11-02", weightKg = 80.0),
        )

        assertEquals(0.0, bodyMetricTrend(entries, BodyMetricKind.WEIGHT).delta, 0.0001)
    }

    private fun metric(
        id: Long,
        date: String = "2026-11-01",
        weightKg: Double? = null,
        bodyFatPercent: Double? = null,
        chestCm: Double? = null,
        waistCm: Double? = null,
        hipCm: Double? = null,
        leftArmCm: Double? = null,
        rightArmCm: Double? = null,
        leftThighCm: Double? = null,
        rightThighCm: Double? = null,
    ) = BodyMetricEntry(
        id = id,
        date = LocalDate.parse(date),
        weightKg = weightKg,
        bodyFatPercent = bodyFatPercent,
        chestCm = chestCm,
        waistCm = waistCm,
        hipCm = hipCm,
        leftArmCm = leftArmCm,
        rightArmCm = rightArmCm,
        leftThighCm = leftThighCm,
        rightThighCm = rightThighCm,
    )
}
