package com.gymfiik.app.data.backup

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequest
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

/** Agendamento do backup automático, abstraído para testar a tela sem WorkManager. */
interface AutoBackupScheduler {
    fun schedule(intervalDays: Int)
    fun cancel()
    fun runNow()

    companion object {
        const val PERIODIC_WORK_NAME = "gymfiik_auto_backup"
        const val ONE_TIME_WORK_NAME = "gymfiik_auto_backup_now"
    }
}

/** Agenda o worker com WorkManager (JobScheduler no Android 8+). */
class WorkManagerAutoBackupScheduler(private val context: Context) : AutoBackupScheduler {
    private val manager: WorkManager get() = WorkManager.getInstance(context.applicationContext)

    override fun schedule(intervalDays: Int) {
        val request = PeriodicWorkRequest.Builder(
            AutoBackupWorker::class.java,
            intervalDays.toLong(),
            TimeUnit.DAYS,
        )
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.MINUTES)
            .build()
        manager.enqueueUniquePeriodicWork(
            AutoBackupScheduler.PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }

    override fun cancel() {
        manager.cancelUniqueWork(AutoBackupScheduler.PERIODIC_WORK_NAME)
    }

    override fun runNow() {
        manager.enqueueUniqueWork(
            AutoBackupScheduler.ONE_TIME_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequest.Builder(AutoBackupWorker::class.java).build(),
        )
    }
}
