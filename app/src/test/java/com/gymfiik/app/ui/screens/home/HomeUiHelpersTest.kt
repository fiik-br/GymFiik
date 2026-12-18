package com.gymfiik.app.ui.screens.home

import com.gymfiik.app.domain.model.SessionVolumePoint
import com.gymfiik.app.domain.model.TrainingWeekdays
import com.gymfiik.app.domain.model.WorkoutSession
import com.gymfiik.app.domain.model.WorkoutTemplate
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Covers the pure Home summary helpers: picking the ongoing session
 * out of the repository's newest-first list, the "último treino"
 * summary (latest session excluding the running one) and the session
 * title resolution (ficha name, hand-edited/missing fallback or
 * "Treino livre").
 */
class HomeUiHelpersTest {

    private fun session(
        id: Long,
        startedAt: Long = id,
        finishedAt: Long? = startedAt + 3_600_000L,
        templateId: Long? = null,
    ) = WorkoutSession(
        id = id,
        templateId = templateId,
        startedAt = startedAt,
        finishedAt = finishedAt,
    )

    // ongoingSession --------------------------------------------------------

    @Test
    fun ongoingSessionIsTheNewestUnfinished() {
        val newestUnfinished = session(id = 3, startedAt = 30, finishedAt = null)
        val sessions = listOf(
            newestUnfinished,
            session(id = 2, startedAt = 20),
            session(id = 1, startedAt = 10, finishedAt = null),
        )

        assertEquals(newestUnfinished, ongoingSession(sessions))
    }

    @Test
    fun ongoingSessionIsNullWhenEverythingIsFinished() {
        assertNull(
            ongoingSession(
                listOf(session(id = 2, startedAt = 20), session(id = 1, startedAt = 10))
            )
        )
    }

    @Test
    fun ongoingSessionIsNullWithoutSessions() {
        assertNull(ongoingSession(emptyList()))
    }

    // lastSessionSummary ----------------------------------------------------

    @Test
    fun lastSessionSummaryIsTheNewestOverallWhenNothingRuns() {
        val newest = session(id = 2, startedAt = 20)
        val sessions = listOf(newest, session(id = 1, startedAt = 10))

        assertEquals(newest, lastSessionSummary(sessions, ongoing = null))
    }

    @Test
    fun lastSessionSummarySkipsTheRunningSession() {
        val running = session(id = 3, startedAt = 30, finishedAt = null)
        val previous = session(id = 2, startedAt = 20)
        val sessions = listOf(running, previous, session(id = 1, startedAt = 10))

        assertEquals(previous, lastSessionSummary(sessions, ongoing = running))
    }

    @Test
    fun lastSessionSummaryIsNullWhenTheRunningWorkoutIsTheOnlyRecord() {
        val running = session(id = 1, startedAt = 10, finishedAt = null)

        assertNull(lastSessionSummary(listOf(running), ongoing = running))
    }

    @Test
    fun lastSessionSummaryIsNullWithoutSessions() {
        assertNull(lastSessionSummary(emptyList(), ongoing = null))
    }

    // sessionTitle ----------------------------------------------------------

    @Test
    fun sessionTitleUsesTheFichaName() {
        val templates = mapOf(
            10L to WorkoutTemplate(id = 10, name = "Peito e Tríceps"),
        )

        assertEquals(
            "Peito e Tríceps",
            sessionTitle(session(id = 1, templateId = 10), templates),
        )
    }

    @Test
    fun sessionTitleFallsBackToFichaIdForMissingRow() {
        assertEquals(
            "Ficha #99",
            sessionTitle(session(id = 1, templateId = 99), emptyMap()),
        )
    }

    @Test
    fun freeWorkoutHasItsOwnTitle() {
        assertEquals("Treino livre", sessionTitle(session(id = 1), emptyMap()))
    }

    @Test
    fun streakCountsConsecutiveFinishedDays() {
        val today = LocalDate.of(2026, 11, 30)
        fun sessionOn(daysAgo: Long, id: Long) = session(
            id = id,
            startedAt = today.minusDays(daysAgo).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )

        val sessions = listOf(sessionOn(0, 1), sessionOn(1, 2), sessionOn(3, 3))
        assertEquals(2, trainingStreakDays(sessions, today, ZoneOffset.UTC))
    }

    @Test
    fun streakIsAbsentWithoutSessions() {
        assertNull(trainingStreakDays(emptyList(), LocalDate.of(2026, 11, 30), ZoneOffset.UTC))
    }

    @Test
    fun streakSkipsConfiguredRestDays() {
        // Segunda 07/12; agenda seg/qua/sex (sugestão de 3 dias).
        val today = LocalDate.of(2026, 12, 7)
        val mask = TrainingWeekdays.suggestedMask(3)
        fun sessionOn(daysAgo: Long, id: Long) = session(
            id = id,
            startedAt = today.minusDays(daysAgo).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        // Treinou hoje (seg), sex e qua: os descansos no meio não quebram.
        val sessions = listOf(sessionOn(0, 1), sessionOn(3, 2), sessionOn(5, 3))
        assertEquals(3, trainingStreakDays(sessions, today, ZoneOffset.UTC, trainingDaysMask = mask))
    }

    @Test
    fun streakBreaksOnMissedTrainingDay() {
        val today = LocalDate.of(2026, 12, 7)
        val mask = TrainingWeekdays.suggestedMask(3)
        fun sessionOn(daysAgo: Long, id: Long) = session(
            id = id,
            startedAt = today.minusDays(daysAgo).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        // A sexta (3 dias atrás) foi pulada: a sequência para nela.
        val sessions = listOf(sessionOn(0, 1), sessionOn(6, 2))
        assertEquals(1, trainingStreakDays(sessions, today, ZoneOffset.UTC, trainingDaysMask = mask))
    }

    @Test
    fun streakSurvivesTodayAsRestDay() {
        // Hoje (ter) é descanso: ainda não treinou, mas não quebra nada.
        val today = LocalDate.of(2026, 12, 8)
        val mask = TrainingWeekdays.suggestedMask(3)
        fun sessionOn(daysAgo: Long, id: Long) = session(
            id = id,
            startedAt = today.minusDays(daysAgo).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        val sessions = listOf(sessionOn(1, 1), sessionOn(4, 2), sessionOn(6, 3))
        assertEquals(3, trainingStreakDays(sessions, today, ZoneOffset.UTC, trainingDaysMask = mask))
    }

    @Test
    fun progressUsesCompletedAndTargetSets() {
        assertEquals(0.5f, templateProgressFraction(completedSets = 3, targetSets = 6), 0f)
        assertEquals(0f, templateProgressFraction(completedSets = 4, targetSets = 0), 0f)
    }

    // previousSessionSummary ----------------------------------------------

    @Test
    fun previousSessionSummarySkipsRunningAndLast() {
        val running = session(id = 3, startedAt = 30, finishedAt = null)
        val last = session(id = 2, startedAt = 20)
        val previous = session(id = 1, startedAt = 10)
        val sessions = listOf(running, last, previous)
        assertEquals(previous, previousSessionSummary(sessions, ongoing = running, last = last))
    }

    @Test
    fun previousSessionSummaryIsNullWithoutPrevious() {
        val last = session(id = 2, startedAt = 20)
        assertNull(previousSessionSummary(listOf(last), ongoing = null, last = last))
    }

    // lastSessionOfTemplate / previousSessionOfTemplate --------------------

    @Test
    fun lastSessionOfTemplateIgnoresOtherRoutines() {
        val legNew = session(id = 4, startedAt = 40, templateId = 10)
        val armNew = session(id = 3, startedAt = 30, templateId = 20)
        val legOld = session(id = 2, startedAt = 20, templateId = 10)
        val runningLeg = session(id = 5, startedAt = 50, finishedAt = null, templateId = 10)
        val sessions = listOf(runningLeg, legNew, armNew, legOld)

        assertEquals(legNew, lastSessionOfTemplate(sessions, templateId = 10, ongoing = runningLeg))
        assertEquals(
            legOld,
            previousSessionOfTemplate(sessions, templateId = 10, ongoing = runningLeg, last = legNew),
        )
        assertEquals(armNew, lastSessionOfTemplate(sessions, templateId = 20, ongoing = runningLeg))
        assertNull(previousSessionOfTemplate(sessions, templateId = 20, ongoing = runningLeg, last = armNew))
        assertNull(lastSessionOfTemplate(sessions, templateId = 99, ongoing = runningLeg))
    }

    // sessionVolumeKg / sessionSetCount ----------------------------------

    @Test
    fun sessionVolumeKgSumsWeightTimesReps() {
        val points = listOf(
            SessionVolumePoint(sessionId = 1, startedAt = 10, exerciseName = "A", weightKg = 10.0, reps = 10),
            SessionVolumePoint(sessionId = 1, startedAt = 10, exerciseName = "A", weightKg = 12.0, reps = 8),
            SessionVolumePoint(sessionId = 2, startedAt = 20, exerciseName = "B", weightKg = 5.0, reps = 5),
        )
        assertEquals(196.0, sessionVolumeKg(points, 1), 0.001)
        assertEquals(0.0, sessionVolumeKg(points, 99), 0.001)
    }

    @Test
    fun sessionSetCountCountsLoggedSets() {
        val points = listOf(
            SessionVolumePoint(sessionId = 1, startedAt = 10, exerciseName = "A", weightKg = 10.0, reps = 10),
            SessionVolumePoint(sessionId = 1, startedAt = 10, exerciseName = "A", weightKg = 12.0, reps = 8),
        )
        assertEquals(2, sessionSetCount(points, 1))
        assertEquals(0, sessionSetCount(points, 2))
    }

    // volumeVariationPercent ----------------------------------------------

    @Test
    fun volumeVariationPercentComputesDelta() {
        assertEquals(6.4, volumeVariationPercent(106.4, 100.0)!!, 0.01)
        assertEquals(-50.0, volumeVariationPercent(50.0, 100.0)!!, 0.01)
    }

    @Test
    fun volumeVariationPercentReturnsNullWithoutBase() {
        assertNull(volumeVariationPercent(100.0, 0.0))
    }

    // sessionsInMonth -----------------------------------------------------

    @Test
    fun sessionsInMonthCountsFinishedSessions() {
        val today = LocalDate.of(2026, 11, 30)
        fun sessionOn(daysAgo: Long, id: Long, finished: Boolean = true) = session(
            id = id,
            startedAt = today.minusDays(daysAgo).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            finishedAt = if (finished) today.minusDays(daysAgo).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() + 3_600_000L else null,
        )
        val sessions = listOf(
            sessionOn(0, 1),
            sessionOn(1, 2),
            sessionOn(40, 3), // previous month
            sessionOn(0, 4, finished = false), // ongoing
        )
        assertEquals(2, sessionsInMonth(sessions, java.time.YearMonth.of(2026, 11), ZoneOffset.UTC))
    }

    // formatVolumeKg -----------------------------------------------------

    @Test
    fun formatVolumeKgUsesPtBrGrouping() {
        assertEquals("14.280 kg", formatVolumeKg(14280.0))
        assertEquals("1.234,5 kg", formatVolumeKg(1234.5))
    }

    // formatTemplateTarget -----------------------------------------------

    @Test
    fun formatTemplateTargetFormatsRanges() {
        assertEquals("4 × 10", formatTemplateTarget(sets = 4, repsMin = 10, repsMax = 10))
        assertEquals("4 × 8–12", formatTemplateTarget(sets = 4, repsMin = 8, repsMax = 12))
        assertEquals("— × —", formatTemplateTarget(sets = null, repsMin = null, repsMax = null))
    }
}
