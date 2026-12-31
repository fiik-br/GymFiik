package com.gymfiik.app.data.reminder

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

/** Agendamento diário dos lembretes locais via WorkManager (offline). */
object ReminderScheduler {
    const val PERIODIC_WORK_NAME = "gymfiik_daily_reminders"

    /** Mantém o worker ativo só enquanto pelo menos um lembrete está ligado. */
    fun sync(context: Context, workoutRemindersEnabled: Boolean, backupReminderEnabled: Boolean) {
        val manager = WorkManager.getInstance(context.applicationContext)
        if (!workoutRemindersEnabled && !backupReminderEnabled) {
            manager.cancelUniqueWork(PERIODIC_WORK_NAME)
            return
        }
        val request = PeriodicWorkRequest.Builder(
            ReminderWorker::class.java,
            1,
            TimeUnit.DAYS,
        )
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.MINUTES)
            .build()
        manager.enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }
}
