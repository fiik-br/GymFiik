package com.gymfiik.app.ui.screens.daily

import com.gymfiik.app.domain.model.DailyTask
import com.gymfiik.app.domain.model.TaskCompletion
import com.gymfiik.app.domain.model.isScheduledOn
import com.gymfiik.app.domain.model.withWeekday
import java.time.DayOfWeek
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Filtro das tarefas do dia e conclusões de hoje. */
class DailyHelpersTest {

    private val whey = DailyTask(id = 1, title = "Tomar whey", weekdayMask = 0)
    private val creatina = DailyTask(
        id = 2,
        title = "Tomar creatina",
        weekdayMask = 0.withWeekday(DayOfWeek.MONDAY, true)
            .withWeekday(DayOfWeek.WEDNESDAY, true),
    )

    @Test
    fun maskZeroMeansEveryDay() {
        assertTrue(whey.isScheduledOn(DayOfWeek.SUNDAY))
        assertTrue(creatina.isScheduledOn(DayOfWeek.WEDNESDAY))
        assertFalse(creatina.isScheduledOn(DayOfWeek.TUESDAY))
    }

    @Test
    fun tasksForDayFiltersBySchedule() {
        val tasks = listOf(whey, creatina)

        assertEquals(listOf(whey, creatina), tasksForDay(tasks, DayOfWeek.MONDAY))
        assertEquals(listOf(whey), tasksForDay(tasks, DayOfWeek.TUESDAY))
    }

    @Test
    fun completedIdsAreOnlyTodays() {
        val today = LocalDate.of(2026, 12, 7)
        val completions = listOf(
            TaskCompletion(taskId = 1, date = today, xpAwarded = 25),
            TaskCompletion(taskId = 2, date = today.minusDays(1), xpAwarded = 10),
        )

        assertEquals(setOf(1L), completedTaskIds(completions, today))
    }
}
