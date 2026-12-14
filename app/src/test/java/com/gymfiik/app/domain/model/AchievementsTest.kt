package com.gymfiik.app.domain.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Marcos da jornada e retrospectiva mensal derivados do histórico. */
class AchievementsTest {

    private fun session(
        date: LocalDate,
        finished: Boolean = true,
        sets: Int = 2,
    ): Triple<Long, Long?, List<WorkoutSet>> {
        val millis = date.atStartOfDay(java.time.ZoneId.systemDefault())
            .toInstant().toEpochMilli()
        return Triple(
            millis,
            if (finished) millis + 3_600_000L else null,
            List(sets) { WorkoutSet(setNumber = it + 1, reps = 10, weightKg = 50.0) },
        )
    }

    @Test
    fun achievementsIncludeFirstLevelUpsAndReturns() {
        val jan = LocalDate.of(2026, 1, 5)
        val sessions = listOf(
            session(jan),
            // ~2.500 pontos em uma sessão pesada para cruzar o Bronze II.
            Triple(
                jan.plusDays(2).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli(),
                jan.plusDays(2).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli() + 3_600_000L,
                List(30) { WorkoutSet(setNumber = it + 1, reps = 20, weightKg = 100.0) },
            ),
            session(jan.plusDays(40)),
        )

        val achievements = buildAchievements(sessions)

        assertTrue(achievements.any { it.title.contains("Primeiro treino") })
        assertTrue(achievements.any { it.title.contains("Bronze II") })
        assertTrue(achievements.any { it.title.contains("De volta") })
        assertTrue(achievements.zipWithNext().all { (a, b) -> a.dateMillis >= b.dateMillis })
    }

    @Test
    fun monthlyRecapCountsOnlyTheMonth() {
        val month = YearMonth.of(2026, 12)
        val sessions = listOf(
            session(LocalDate.of(2026, 12, 1)),
            session(LocalDate.of(2026, 12, 3)),
            session(LocalDate.of(2026, 11, 30)),
        )

        val recap = buildMonthlyRecap(
            month = month,
            sessions = sessions,
            waterByDate = mapOf(
                LocalDate.of(2026, 12, 1) to 2_000,
                LocalDate.of(2026, 12, 2) to 500,
            ),
            waterGoalMl = 2_000,
            tasksCompletedInMonth = 4,
            currentPoints = 3_000L,
        )

        assertEquals(2, recap.sessions)
        assertEquals(2, recap.activeDays)
        assertEquals(1, recap.previousMonthSessions)
        assertEquals(1, recap.waterDaysOnGoal)
        assertEquals(4, recap.tasksCompleted)
        assertEquals("Bronze II", recap.currentRankLabel)
        assertTrue(recap.totalVolumeKg > 0)
    }
}
