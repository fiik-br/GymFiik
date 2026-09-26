package com.gymfiik.app.ui.screens.tabs

import com.gymfiik.app.domain.model.SessionVolumePoint
import com.gymfiik.app.domain.model.WorkoutSession
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class ProfileViewModelTest {

    private val zone: ZoneId = ZoneId.of("America/Sao_Paulo")
    private val now: ZonedDateTime = ZonedDateTime.of(2026, 9, 25, 15, 0, 0, 0, zone) // sexta

    private fun pointAt(dateTime: ZonedDateTime, weightKg: Double, reps: Int, sessionId: Long = 1) =
        SessionVolumePoint(
            sessionId = sessionId,
            startedAt = dateTime.toInstant().toEpochMilli(),
            exerciseName = null,
            weightKg = weightKg,
            reps = reps,
        )

    @Test
    fun `day buckets split into six four-hour blocks`() {
        val points = listOf(
            pointAt(now.withHour(10).withMinute(30), 50.0, 10), // bloco 8h-12h
            pointAt(now.withHour(19).withMinute(15), 40.0, 8),  // bloco 16h-20h
        )
        val buckets = bucketVolume(points, ChartPeriod.DIA, now, zone)
        assertEquals(6, buckets.size)
        assertEquals(500.0, buckets[2].valueKg, 0.001)
        assertEquals(320.0, buckets[4].valueKg, 0.001)
        assertEquals(0.0, buckets[0].valueKg, 0.001)
    }

    @Test
    fun `week buckets ignore points outside the current week`() {
        val points = listOf(
            pointAt(now.withHour(12), 100.0, 10),          // sexta (semana atual)
            pointAt(now.minusDays(7).withHour(12), 60.0, 5), // semana anterior
        )
        val buckets = bucketVolume(points, ChartPeriod.SEMANA, now, zone)
        assertEquals(7, buckets.size)
        assertEquals(1000.0, buckets[4].valueKg, 0.001) // sexta = índice 4
        assertEquals(1000.0, buckets.sumOf { it.valueKg }, 0.001)
    }

    @Test
    fun `month buckets cover all weeks while year buckets have twelve months`() {
        val monthBuckets = bucketVolume(emptyList(), ChartPeriod.MES, now, zone)
        assertEquals(5, monthBuckets.size) // setembro/2026 tem 30 dias → 5 blocos de 7 dias
        val yearBuckets = bucketVolume(emptyList(), ChartPeriod.ANO, now, zone)
        assertEquals(12, yearBuckets.size)
        assertEquals("Set", yearBuckets[8].label)
    }

    @Test
    fun `countSessionsInPeriod counts only finished sessions inside the window`() {
        val sessions = listOf(
            WorkoutSession(id = 1, startedAt = now.withHour(9).toInstant().toEpochMilli(), finishedAt = now.withHour(10).toInstant().toEpochMilli()),
            WorkoutSession(id = 2, startedAt = now.withHour(11).toInstant().toEpochMilli(), finishedAt = null), // em andamento
            WorkoutSession(id = 3, startedAt = now.minusMonths(2).toInstant().toEpochMilli(), finishedAt = now.minusMonths(2).toInstant().toEpochMilli()),
        )
        assertEquals(1, countSessionsInPeriod(sessions, ChartPeriod.DIA, now))
        assertEquals(1, countSessionsInPeriod(sessions, ChartPeriod.SEMANA, now))
        assertEquals(1, countSessionsInPeriod(sessions, ChartPeriod.MES, now))
        assertEquals(2, countSessionsInPeriod(sessions, ChartPeriod.ANO, now))
    }

    @Test
    fun `period detail totals volume, counts sessions and averages duration`() {
        val nineHundred = now.withHour(9)
        val sessions = listOf(
            WorkoutSession(
                id = 7, startedAt = nineHundred.toInstant().toEpochMilli(),
                finishedAt = nineHundred.plusMinutes(40).toInstant().toEpochMilli(),
            ),
            WorkoutSession( // fora da janela (mês passado), volume não conta
                id = 8, startedAt = now.minusMonths(1).toInstant().toEpochMilli(),
                finishedAt = now.minusMonths(1).toInstant().toEpochMilli(),
            ),
        )
        val points = listOf(
            SessionVolumePoint(7, nineHundred.toInstant().toEpochMilli(), "Supino", 100.0, 10),
            SessionVolumePoint(7, nineHundred.toInstant().toEpochMilli(), "Agachamento", 50.0, 4),
            SessionVolumePoint(8, now.minusMonths(1).toInstant().toEpochMilli(), "Supino", 999.0, 10),
        )
        val detail = computePeriodDetail(points, sessions, emptyMap(), ChartPeriod.DIA, now)
        assertEquals(1200.0, detail.totalVolumeKg, 0.001)
        assertEquals(1, detail.sessionCount)
        assertEquals(40.0, detail.avgSessionMinutes, 0.001)
        assertEquals(1, detail.sessions.size)
        assertEquals(1200.0, detail.sessions.first().volumeKg, 0.001)
        assertEquals("Treino livre", detail.sessions.first().title)
    }

    @Test
    fun `top exercises are sorted by volume and best bucket highlights the peak`() {
        val points = listOf(
            SessionVolumePoint(7, now.withHour(9).toInstant().toEpochMilli(), "Supino", 100.0, 10),  // 1000
            SessionVolumePoint(7, now.withHour(9).toInstant().toEpochMilli(), "Agachamento", 80.0, 10), // 800
            SessionVolumePoint(7, now.withHour(19).toInstant().toEpochMilli(), "Supino", 40.0, 5),      // 200
        )
        val sessions = listOf(
            WorkoutSession(
                id = 7, startedAt = now.withHour(9).toInstant().toEpochMilli(),
                finishedAt = now.withHour(10).toInstant().toEpochMilli(),
            ),
        )
        val detail = computePeriodDetail(points, sessions, emptyMap(), ChartPeriod.DIA, now)
        assertEquals(listOf("Supino" to 1200.0, "Agachamento" to 800.0), detail.topExercises)
        assertEquals("8h", detail.bestBucket?.label)
    }
}
