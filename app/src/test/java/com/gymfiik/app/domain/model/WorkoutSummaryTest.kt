package com.gymfiik.app.domain.model

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Resumo pós-treino: XP, nível, recorde pessoal e missão semanal. */
class WorkoutSummaryTest {

    private fun set(reps: Int, kg: Double, number: Int = 1) =
        WorkoutSet(setNumber = number, reps = reps, weightKg = kg)

    @Test
    fun summaryComputesXpVolumeAndLevelUp() {
        val summary = buildWorkoutSummary(
            startedAt = 0L,
            finishedAt = 3_600_000L,
            exercises = listOf("Supino" to listOf(set(10, 100.0), set(10, 100.0, 2))),
            previousTotalPoints = 2_490L,
            previousBestByExercise = emptyMap(),
            exerciseIds = mapOf("Supino" to 1L),
            weeklySessionsBefore = 1,
            weeklyGoal = 3,
        )

        // 2 séries de 100x10 com bônus: (1100)*0,1*2 = 220 pts.
        assertEquals(220L, summary.xpEarned)
        assertEquals(2_200.0, summary.volumeKg, 0.001)
        assertEquals(2, summary.setCount)
        assertEquals(3_600_000L, summary.durationMillis)
        assertEquals("Bronze I", summary.previousRank.label)
        assertEquals("Bronze II", summary.newRank.label)
        assertTrue(summary.leveledUp)
        assertEquals("Novo nível: Bronze II!", summary.levelUpMessage)
        assertEquals(listOf("Supino"), summary.personalRecordExercises)
        assertTrue(summary.helpedWeeklyGoal)
    }

    @Test
    fun personalRecordHelperRequiresPositiveAndHigherLoad() {
        assertTrue(isPersonalRecord(100.0, null))
        assertTrue(isPersonalRecord(100.0, 99.5))
        assertFalse(isPersonalRecord(100.0, 100.0))
        assertFalse(isPersonalRecord(100.0, 100.5))
        assertFalse(isPersonalRecord(0.0, null))
        assertFalse(isPersonalRecord(null, null))
    }

    @Test
    fun personalRecordRequiresBeatingPreviousBest() {
        val summary = buildWorkoutSummary(
            startedAt = 0L,
            finishedAt = 60_000L,
            exercises = listOf("Supino" to listOf(set(10, 100.0))),
            previousTotalPoints = 0L,
            previousBestByExercise = mapOf(1L to 100.0),
            exerciseIds = mapOf("Supino" to 1L),
            weeklySessionsBefore = 2,
            weeklyGoal = 3,
        )

        assertTrue(summary.personalRecordExercises.isEmpty())
        assertFalse(summary.leveledUp)
        assertEquals(null, summary.levelUpMessage)
    }

    @Test
    fun warmupSetsAreExcludedFromSummaryByDefault() {
        val warmup = WorkoutSet(
            setNumber = 1,
            reps = 10,
            weightKg = 100.0,
            setType = WorkoutSetType.WARMUP,
        )
        val working = set(10, 50.0, 2)
        val summary = buildWorkoutSummary(
            startedAt = 0L,
            finishedAt = 60_000L,
            exercises = listOf("Supino" to listOf(warmup, working)),
            previousTotalPoints = 0L,
            previousBestByExercise = mapOf(1L to 60.0),
            exerciseIds = mapOf("Supino" to 1L),
            weeklySessionsBefore = 0,
            weeklyGoal = 3,
        )

        // Só a série principal (50x10 = 550 -> 55 pts) entra; aquecimento de 100 kg não vira recorde.
        assertEquals(55L, summary.xpEarned)
        // Volume bruto com bônus de repetições: 50 × 10 × 1,1 = 550.
        assertEquals(550.0, summary.volumeKg, 0.001)
        assertEquals(1, summary.setCount)
        assertTrue(summary.personalRecordExercises.isEmpty())
        assertTrue(summary.helpedWeeklyGoal)
    }

    @Test
    fun warmupSetsCountWhenRankingIncludesWarmups() {
        val warmup = WorkoutSet(
            setNumber = 1,
            reps = 10,
            weightKg = 100.0,
            setType = WorkoutSetType.WARMUP,
        )
        val working = set(10, 100.0, 2)
        val summary = buildWorkoutSummary(
            startedAt = 0L,
            finishedAt = 60_000L,
            exercises = listOf("Supino" to listOf(warmup, working)),
            previousTotalPoints = 0L,
            previousBestByExercise = emptyMap(),
            exerciseIds = mapOf("Supino" to 1L),
            weeklySessionsBefore = 3,
            weeklyGoal = 3,
            includeWarmups = true,
        )

        assertEquals(220L, summary.xpEarned)
        assertEquals(2_200.0, summary.volumeKg, 0.001)
        assertEquals(2, summary.setCount)
        assertEquals(listOf("Supino"), summary.personalRecordExercises)
        // Meta semanal já batida antes do treino: este não "ajudou".
        assertFalse(summary.helpedWeeklyGoal)
    }

    @Test
    fun weeklyGoalCountsOnlySessionsInsideTheWeek() {
        val today = LocalDate.of(2026, 12, 7) // segunda-feira
        val zone = java.time.ZoneId.systemDefault()
        fun millis(date: LocalDate) = date.atStartOfDay(zone).toInstant().toEpochMilli()

        val startedAts = listOf(
            millis(today),
            millis(today.plusDays(2)),
            millis(today.minusDays(1)),
            millis(today.plusDays(7)),
        )

        assertEquals(2, countSessionsThisWeek(startedAts, today))
        assertEquals(today, weekStart(today.plusDays(6)))
    }
}
