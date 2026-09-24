package com.gymfiik.app.ui.screens.history

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Covers the duration label of the session detail (history shows
 * "detalhes básicos da sessão").
 */
class SessionDurationLabelTest {

    @Test
    fun unfinishedSessionHasNoDurationLabel() {
        assertNull(sessionDurationLabel(startedAt = 0L, finishedAt = null))
    }

    @Test
    fun subMinuteWorkoutShowsLessThanOneMinute() {
        assertEquals(
            "menos de 1 min",
            sessionDurationLabel(startedAt = 0L, finishedAt = 30_000L),
        )
    }

    @Test
    fun wholeMinutesAreShown() {
        assertEquals("1 min", sessionDurationLabel(startedAt = 0L, finishedAt = 60_000L))
        assertEquals("61 min", sessionDurationLabel(startedAt = 0L, finishedAt = 3_660_000L))
    }

    @Test
    fun clockSkewNeverShowsNegativeDuration() {
        assertEquals(
            "menos de 1 min",
            sessionDurationLabel(startedAt = 60_000L, finishedAt = 0L),
        )
    }
}
