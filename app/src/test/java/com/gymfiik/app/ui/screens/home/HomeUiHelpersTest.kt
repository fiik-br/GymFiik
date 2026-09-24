package com.gymfiik.app.ui.screens.home

import com.gymfiik.app.domain.model.WorkoutSession
import com.gymfiik.app.domain.model.WorkoutTemplate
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
}
