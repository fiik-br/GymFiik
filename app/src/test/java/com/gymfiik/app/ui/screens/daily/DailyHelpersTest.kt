package com.gymfiik.app.ui.screens.daily

import com.gymfiik.app.domain.model.DailyTask
import com.gymfiik.app.domain.model.MAX_XP_TASKS_PER_DAY
import com.gymfiik.app.domain.model.TaskCompletion
import com.gymfiik.app.domain.model.WaterLog
import com.gymfiik.app.domain.model.isScheduledOn
import com.gymfiik.app.domain.model.withWeekday
import com.gymfiik.app.domain.model.xpAwardForNewCompletion
import com.gymfiik.app.domain.model.xpRouletteSteps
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

    @Test
    fun waterBucketsWeekStartsOnMonday() {
        val today = LocalDate.of(2026, 12, 16) // Wednesday
        val monday = today.minusDays(2)
        val history = listOf(
            WaterLog(date = monday, ml = 1500),
            WaterLog(date = today, ml = 2500),
            WaterLog(date = today.minusWeeks(1), ml = 999),
        )

        val buckets = waterBuckets(history, WaterPeriod.SEMANA, today)

        assertEquals(7, buckets.size)
        assertEquals(1500, buckets.first().ml)
        assertEquals(0, buckets[1].ml)
        assertEquals(2500, buckets[2].ml)
        assertTrue(buckets[2].isToday)
        assertEquals(3, waterPeriodDays(WaterPeriod.SEMANA, today))
    }

    @Test
    fun waterBucketsMonthAndYearAggregate() {
        val today = LocalDate.of(2026, 12, 16)
        val history = listOf(
            WaterLog(date = LocalDate.of(2026, 12, 1), ml = 2000),
            WaterLog(date = LocalDate.of(2026, 12, 16), ml = 500),
            WaterLog(date = LocalDate.of(2026, 1, 10), ml = 1000),
            WaterLog(date = LocalDate.of(2025, 12, 10), ml = 7777),
        )

        val month = waterBuckets(history, WaterPeriod.MES, today)
        assertEquals(31, month.size)
        assertEquals(2000, month.first().ml)
        assertEquals(500, month[15].ml)

        val year = waterBuckets(history, WaterPeriod.ANO, today)
        assertEquals(12, year.size)
        assertEquals(1000, year[0].ml)
        assertEquals(2500, year[11].ml)

        assertEquals(1, waterDaysOnGoal(history, WaterPeriod.ANO, today))
        assertEquals(16, waterPeriodDays(WaterPeriod.MES, today))
    }

    @Test
    fun xpAwardStopsAfterDailyCap() {
        assertEquals(25, xpAwardForNewCompletion(0, 25))
        assertEquals(25, xpAwardForNewCompletion(MAX_XP_TASKS_PER_DAY - 1, 25))
        assertEquals(0, xpAwardForNewCompletion(MAX_XP_TASKS_PER_DAY, 25))
        assertEquals(0, xpAwardForNewCompletion(MAX_XP_TASKS_PER_DAY + 3, 50))
    }

    @Test
    fun rouletteStepsLandOnTargetWithEnoughSpin() {
        for (target in 0..2) {
            for (start in 0..2) {
                val steps = xpRouletteSteps(targetIndex = target, startIndex = start)
                assertEquals(target, steps.last())
                assertTrue(steps.size >= 9)
            }
        }
    }
}
