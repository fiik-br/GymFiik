package com.gymfiik.app.data.reminder

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.gymfiik.app.GymFiikApplication
import com.gymfiik.app.data.backup.AutoBackupOutcome
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.flow.first

/**
 * Verificação diária dos lembretes locais: treino nos dias da ficha e
 * aviso de backup atrasado. Nunca acessa a rede; só lê o banco local,
 * o DataStore e o último resultado do backup automático.
 */
class ReminderWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? GymFiikApplication ?: return Result.success()
        val container = app.container
        val settings = container.settingsRepository
        val now = System.currentTimeMillis()
        val zone = ZoneId.systemDefault()
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()

        val workoutEnabled = settings.workoutRemindersEnabled.first()
        val backupEnabled = settings.backupReminderEnabled.first()
        if (!workoutEnabled && !backupEnabled) return Result.success()
        if (!ReminderNotifier.hasPermission(app)) return Result.success()
        ReminderNotifier.ensureChannels(app)

        if (workoutEnabled) {
            val start = today.atStartOfDay(zone).toInstant().toEpochMilli()
            val end = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
            val due = ReminderRules.workoutReminderDue(
                enabled = true,
                activeTemplates = container.workoutRepository.getActiveTemplates(),
                trainingWeekdaysMask = settings.trainingWeekdaysMask.first(),
                dayOfWeek = today.dayOfWeek,
                alreadyFinishedToday = container.workoutRepository.hasFinishedSessionBetween(start, end),
                lastNotifiedEpochDay = settings.workoutReminderLastNotifiedEpochDay.first(),
                todayEpochDay = today.toEpochDay(),
            )
            if (due) {
                ReminderNotifier.showWorkoutReminder(app)
                settings.setWorkoutReminderLastNotifiedEpochDay(today.toEpochDay())
            }
        }

        if (backupEnabled) {
            val firstUseAt = settings.firstLaunchAt.first()
                ?: now.also { settings.ensureFirstLaunchAt(it) }
            val autoRun = container.autoBackupPreferences.lastRun.first()
            val autoSuccessAt = autoRun
                ?.takeIf { it.outcome == AutoBackupOutcome.SUCCESS }
                ?.at
            val lastBackupAt = ReminderRules.effectiveLastBackupAt(
                manualBackupAt = settings.lastBackupAt.first(),
                autoBackupSuccessAt = autoSuccessAt,
            )
            val due = ReminderRules.backupReminderDue(
                enabled = true,
                lastBackupAt = lastBackupAt,
                firstUseAt = firstUseAt,
                lastNotifiedAt = settings.backupReminderLastNotifiedAt.first(),
                now = now,
            )
            if (due) {
                ReminderNotifier.showBackupReminder(app)
                settings.setBackupReminderLastNotifiedAt(now)
            }
        }
        return Result.success()
    }
}
