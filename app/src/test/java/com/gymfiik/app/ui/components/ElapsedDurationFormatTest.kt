package com.gymfiik.app.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

/** Formato de tempo decorrido (MM:SS, ou HH:MM:SS a partir de 1h). */
class ElapsedDurationFormatTest {

    @Test
    fun zeroIsShown() {
        assertEquals("00:00", formatElapsedDuration(0L))
    }

    @Test
    fun secondsArePadded() {
        assertEquals("00:05", formatElapsedDuration(5_000L))
        assertEquals("00:59", formatElapsedDuration(59_999L))
    }

    @Test
    fun minutesAndSeconds() {
        assertEquals("01:00", formatElapsedDuration(60_000L))
        assertEquals("12:34", formatElapsedDuration(12 * 60_000L + 34_000L))
        assertEquals("59:59", formatElapsedDuration(59 * 60_000L + 59_999L))
    }

    @Test
    fun hoursAreShown() {
        assertEquals("1:00:00", formatElapsedDuration(3_600_000L))
        assertEquals("1:05:30", formatElapsedDuration(3_600_000L + 5 * 60_000L + 30_000L))
    }

    @Test
    fun negativeIsClampedToZero() {
        assertEquals("00:00", formatElapsedDuration(-5_000L))
    }

    @Test
    fun subSecondTruncates() {
        assertEquals("00:01", formatElapsedDuration(1_999L))
    }
}
