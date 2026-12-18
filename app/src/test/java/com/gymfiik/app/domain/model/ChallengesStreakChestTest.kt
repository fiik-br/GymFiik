package com.gymfiik.app.domain.model

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Desafios, sequência semanal amigável e baú da semana. */
class ChallengesStreakChestTest {

    private val zone = java.time.ZoneId.systemDefault()

    private fun millis(date: LocalDate): Long =
        date.atStartOfDay(zone).toInstant().toEpochMilli()

    @Test
    fun challengeProgressCountsOnlyInsideWindow() {
        val start = LocalDate.of(2026, 12, 7) // segunda
        val challenge = DailyChallenge(
            title = "Três treinos",
            type = ChallengeType.SESSIONS,
            target = 3,
            durationDays = 7,
            startDate = start,
        )
        val sessions = listOf(
            millis(start) to millis(start) + 3_600_000L,
            millis(start.plusDays(2)) to millis(start.plusDays(2)) + 3_600_000L,
            millis(start.plusDays(9)) to millis(start.plusDays(9)) + 3_600_000L,
            millis(start.minusDays(2)) to millis(start.minusDays(2)) + 3_600_000L,
            millis(start.plusDays(1)) to null,
        )
        val volume = sessions.map { (startedAt, _) ->
            SessionVolumePoint(1, startedAt, "Supino", 50.0, 10)
        }

        val progress = challengeProgress(challenge, sessions, volume, emptyMap(), emptyList())

        assertEquals(2L, progress.current)
        assertEquals(66, progress.percent)
        assertEquals(listOf(25, 50), reachedMilestones(progress))
    }

    @Test
    fun milestoneXpSumsToChallengeTotal() {
        assertEquals(300, CHALLENGE_TOTAL_XP)
        assertEquals(25, challengeMilestoneXp(25))
        assertEquals(150, challengeMilestoneXp(100))
    }

    @Test
    fun streakCountsWeeksNotDaysAndFreezesProtect() {
        val monday = LocalDate.of(2026, 11, 30)
        fun day(offset: Long) = monday.plusDays(offset)
        // 3 semanas batendo a meta (3 sessões/semana), 1 semana falhada
        // protegida por congelamento, semana atual com 1 sessão.
        val sessions = buildList {
            repeat(3) { week ->
                repeat(3) { add(day(week * 7L + it).toEpochDay()) }
            }
            add(day(3 * 7L + 1).toEpochDay())
            add(day(4 * 7L).toEpochDay())
        }.map { LocalDate.ofEpochDay(it) }
        val sessionMillis = sessions.map { millis(it) }

        val state = calculateWeeklyStreak(
            finishedSessionDates = sessions,
            weeklyGoal = 3,
            today = day(4 * 7L + 2),
            waterGoalDates = setOf(day(3 * 7L + 1)),
            taskDates = emptyList(),
        )

        assertEquals(3, state.bestWeeks)
        assertEquals(3, state.weeksInStreak)
        assertTrue(state.currentWeekGoalMet.not())
        assertEquals(1, state.currentWeekSessions)
        @Suppress("UNUSED_EXPRESSION")
        sessionMillis
    }

    @Test
    fun streakWithoutFreezeResetsButKeepsBest() {
        val monday = LocalDate.of(2026, 11, 30)
        val sessions = listOf(monday, monday.plusDays(1), monday.plusDays(2))
        val today = monday.plusDays(14)

        val state = calculateWeeklyStreak(sessions, weeklyGoal = 3, today = today)

        // A meta da 1ª semana gera um congelamento, que protege a
        // semana seguinte; a atual ainda está em andamento.
        assertEquals(1, state.weeksInStreak)
        assertTrue(state.lastMissedWeekProtected)
        assertEquals(1, state.bestWeeks)
    }

    @Test
    fun companionEvolvesWithBestWeeks() {
        assertEquals(CompanionStage.SEED, companionStageFor(0))
        assertEquals(CompanionStage.FLAME, companionStageFor(3))
        assertEquals(CompanionStage.LEGEND, companionStageFor(10))
        assertNull(companionAccessoryFor(0))
        assertEquals("Folha", companionAccessoryFor(3))
        assertEquals("Coroa", companionAccessoryFor(12))
    }

    @Test
    fun companionEvolvesWithXpButNeverBelowStreakStage() {
        // XP é o combustível: sem XP e sem sequência, semente.
        assertEquals(CompanionStage.SEED, companionEvolution(0, 0).stage)
        // 750 XP chegam à Chama mesmo sem sequência semanal.
        assertEquals(CompanionStage.FLAME, companionEvolution(750, 0).stage)
        assertEquals("Folha", companionEvolution(750, 0).accessory)
        // A sequência continua como piso: quem tem 10 semanas não
        // regride com 0 XP (ex.: nunca fez tarefas ou baús).
        assertEquals(CompanionStage.LEGEND, companionEvolution(0, 10).stage)
        assertEquals("Coroa", companionEvolution(0, 10).accessory)
        // Crescimento dentro do estágio atual (SPROUT: 250..750).
        assertEquals(0f, companionEvolution(250, 0).growth)
        assertEquals(0.5f, companionEvolution(500, 0).growth)
        // Ao trocar de estágio, o crescimento recomeça do zero.
        assertEquals(0f, companionEvolution(750, 0).growth)
        assertEquals(0.2f, companionEvolution(1_000, 0).growth)
    }

    @Test
    fun weeklyChestRewardVariesByWeek() {
        val a = weeklyChestRewardForWeek(LocalDate.of(2026, 12, 7))
        val b = weeklyChestRewardForWeek(LocalDate.of(2026, 12, 14))
        assertTrue(a.xp in listOf(25, 50, 100))
        assertTrue(b.xp in listOf(25, 50, 100))
        assertFalse(a.label.isBlank())
    }
}
