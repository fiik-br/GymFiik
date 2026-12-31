package com.gymfiik.app.data.reminder

import com.gymfiik.app.domain.model.TrainingWeekdays
import com.gymfiik.app.domain.model.WorkoutTemplate
import java.time.DayOfWeek
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Regras dos lembretes locais de treino e de backup atrasado. */
class ReminderRulesTest {

    private val mondayMask = TrainingWeekdays.maskOf(listOf(DayOfWeek.MONDAY))
    private val today = 20_000L
    private val dayMillis = 24L * 60L * 60L * 1000L

    private fun due(
        enabled: Boolean = true,
        templates: List<WorkoutTemplate> = listOf(WorkoutTemplate(name = "ABC", weekdayMask = mondayMask)),
        trainingMask: Int = 0,
        day: DayOfWeek = DayOfWeek.MONDAY,
        finished: Boolean = false,
        lastNotified: Long? = null,
    ) = ReminderRules.workoutReminderDue(
        enabled = enabled,
        activeTemplates = templates,
        trainingWeekdaysMask = trainingMask,
        dayOfWeek = day,
        alreadyFinishedToday = finished,
        lastNotifiedEpochDay = lastNotified,
        todayEpochDay = today,
    )

    @Test
    fun workoutReminderFiresOnScheduledDayWhenNotTrained() {
        assertTrue(due())
        assertFalse(due(day = DayOfWeek.TUESDAY))
    }

    @Test
    fun workoutReminderCanBeDisabledOrAlreadyDone() {
        assertFalse(due(enabled = false))
        assertFalse(due(finished = true))
        assertFalse(due(lastNotified = today))
        assertTrue(due(lastNotified = today - 1))
    }

    @Test
    fun anyDayTemplateFiresEveryDayAndSettingsDaysCanRestrict() {
        val anyDay = listOf(WorkoutTemplate(name = "Livre"))
        assertTrue(due(templates = anyDay, day = DayOfWeek.SUNDAY))
        assertFalse(due(templates = anyDay, day = DayOfWeek.SUNDAY, trainingMask = mondayMask))
        assertTrue(due(templates = anyDay, day = DayOfWeek.MONDAY, trainingMask = mondayMask))
    }

    @Test
    fun noActiveTemplatesMeansNoReminder() {
        assertFalse(due(templates = emptyList()))
    }

    @Test
    fun latestBackupUsesManualOrSuccessfulAutoRun() {
        assertNull(ReminderRules.effectiveLastBackupAt(null, null))
        assertEquals(100L, ReminderRules.effectiveLastBackupAt(100L, null))
        assertEquals(200L, ReminderRules.effectiveLastBackupAt(null, 200L))
        assertEquals(200L, ReminderRules.effectiveLastBackupAt(100L, 200L))
        assertEquals(300L, ReminderRules.effectiveLastBackupAt(300L, 200L))
    }

    @Test
    fun backupReminderWaitsAWeekWithoutNewBackup() {
        val now = 10 * dayMillis
        // Sem backup: conta o primeiro uso.
        assertFalse(
            ReminderRules.backupReminderDue(
                enabled = true,
                lastBackupAt = null,
                firstUseAt = now - 6 * dayMillis,
                lastNotifiedAt = null,
                now = now,
            ),
        )
        assertTrue(
            ReminderRules.backupReminderDue(
                enabled = true,
                lastBackupAt = null,
                firstUseAt = now - 7 * dayMillis,
                lastNotifiedAt = null,
                now = now,
            ),
        )
        // Backup recente não avisa, mesmo com primeiro uso antigo.
        assertFalse(
            ReminderRules.backupReminderDue(
                enabled = true,
                lastBackupAt = now - dayMillis,
                firstUseAt = now - 90 * dayMillis,
                lastNotifiedAt = null,
                now = now,
            ),
        )
        // Desligado nunca avisa; sem referência também não.
        assertFalse(
            ReminderRules.backupReminderDue(
                enabled = false,
                lastBackupAt = null,
                firstUseAt = now - 90 * dayMillis,
                lastNotifiedAt = null,
                now = now,
            ),
        )
        assertFalse(
            ReminderRules.backupReminderDue(
                enabled = true,
                lastBackupAt = null,
                firstUseAt = null,
                lastNotifiedAt = null,
                now = now,
            ),
        )
    }

    @Test
    fun backupReminderRenotifiesOnlyAfterAWeek() {
        val now = 10 * dayMillis
        val overdueBackup = now - 30 * dayMillis
        assertFalse(
            ReminderRules.backupReminderDue(
                enabled = true,
                lastBackupAt = overdueBackup,
                firstUseAt = null,
                lastNotifiedAt = now - 6 * dayMillis,
                now = now,
            ),
        )
        assertTrue(
            ReminderRules.backupReminderDue(
                enabled = true,
                lastBackupAt = overdueBackup,
                firstUseAt = null,
                lastNotifiedAt = now - 7 * dayMillis,
                now = now,
            ),
        )
    }
}
