package com.gymfiik.app.domain.model

import java.time.DayOfWeek
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Agenda semanal das fichas: bitmask, dias e escolha para a Home. */
class WeekdayScheduleTest {

    @Test
    fun maskRoundTripsWeekdays() {
        val mask = 0.withWeekday(DayOfWeek.MONDAY, true)
            .withWeekday(DayOfWeek.WEDNESDAY, true)
            .withWeekday(DayOfWeek.FRIDAY, true)

        assertTrue(mask.hasWeekday(DayOfWeek.MONDAY))
        assertTrue(mask.hasWeekday(DayOfWeek.FRIDAY))
        assertFalse(mask.hasWeekday(DayOfWeek.TUESDAY))
        assertEquals(
            listOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
            mask.weekdays(),
        )
        assertFalse(mask.withWeekday(DayOfWeek.WEDNESDAY, false).hasWeekday(DayOfWeek.WEDNESDAY))
    }

    @Test
    fun templateScheduleIsExplicitOnlyWhenMasked() {
        val anyDay = WorkoutTemplate(name = "Livre")
        val monWed = WorkoutTemplate(name = "ABC", weekdayMask = 0b101)

        assertFalse(anyDay.hasWeekdaySchedule)
        assertFalse(anyDay.isScheduledOn(DayOfWeek.MONDAY))
        assertTrue(monWed.hasWeekdaySchedule)
        assertTrue(monWed.isScheduledOn(DayOfWeek.WEDNESDAY))
        assertFalse(monWed.isScheduledOn(DayOfWeek.TUESDAY))
    }

    @Test
    fun templateForWeekdayPrefersScheduledThenFallsBack() {
        val free = WorkoutTemplate(id = 1, name = "Livre")
        val monday = WorkoutTemplate(
            id = 2,
            name = "Segunda",
            weekdayMask = 0.withWeekday(DayOfWeek.MONDAY, true),
        )
        val templates = listOf(free, monday)

        assertEquals(monday, templateForWeekday(templates, DayOfWeek.MONDAY))
        assertEquals(free, templateForWeekday(templates, DayOfWeek.TUESDAY))
        assertNull(templateForWeekday(emptyList(), DayOfWeek.MONDAY))
    }

    @Test
    fun shortLabelsCoverTheWeek() {
        assertEquals(
            listOf("Seg", "Ter", "Qua", "Qui", "Sex", "Sáb", "Dom"),
            DayOfWeek.entries.map(::weekdayShortLabel),
        )
    }
}
