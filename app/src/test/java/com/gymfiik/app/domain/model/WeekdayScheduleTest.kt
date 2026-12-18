package com.gymfiik.app.domain.model

import java.time.DayOfWeek
import java.time.LocalDate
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

    @Test
    fun missedWorkoutDateUsesSelectedPreviousDay() {
        val thursday = LocalDate.of(2026, 12, 17)
        assertEquals(
            LocalDate.of(2026, 12, 16),
            missedWorkoutDate(thursday, DayOfWeek.WEDNESDAY),
        )
        assertEquals(
            LocalDate.of(2026, 12, 14),
            missedWorkoutDate(thursday, DayOfWeek.MONDAY),
        )
        // Domingo escolhido na segunda-feira é o dia anterior.
        assertEquals(
            LocalDate.of(2026, 12, 13),
            missedWorkoutDate(LocalDate.of(2026, 12, 14), DayOfWeek.SUNDAY),
        )
        // Dia à frente não conta como perdido.
        assertNull(missedWorkoutDate(thursday, DayOfWeek.FRIDAY))
        // O próprio dia de hoje não vira dia perdido.
        assertNull(missedWorkoutDate(thursday, DayOfWeek.THURSDAY))
    }

    @Test
    fun missedWorkoutDateFallsBackToTemplateSchedule() {
        val thursday = LocalDate.of(2026, 12, 17)
        val monWedFri = 0
            .withWeekday(DayOfWeek.MONDAY, true)
            .withWeekday(DayOfWeek.WEDNESDAY, true)
            .withWeekday(DayOfWeek.FRIDAY, true)

        assertEquals(
            LocalDate.of(2026, 12, 16),
            missedWorkoutDate(thursday, weekdayMask = monWedFri),
        )
        // Ficha agendada para hoje não tem dia perdido.
        assertNull(missedWorkoutDate(LocalDate.of(2026, 12, 16), weekdayMask = monWedFri))
        // Virada da semana: domingo agendado conta como ontem na segunda.
        val sundayOnly = 0.withWeekday(DayOfWeek.SUNDAY, true)
        assertEquals(
            LocalDate.of(2026, 12, 13),
            missedWorkoutDate(LocalDate.of(2026, 12, 14), weekdayMask = sundayOnly),
        )
        // Dia agendado da semana anterior (não ontem) fica de fora.
        val fridayOnly = 0.withWeekday(DayOfWeek.FRIDAY, true)
        assertNull(missedWorkoutDate(LocalDate.of(2026, 12, 14), weekdayMask = fridayOnly))
        // Ficha sem agenda fixa não tem dia perdido.
        assertNull(missedWorkoutDate(thursday, weekdayMask = 0))
    }
}
