package com.gymfiik.app.data.backup

import android.content.Context
import android.net.Uri
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.gymfiik.app.GymFiikApplication

/**
 * Trabalho periódico (ou pontual, pelo botão "Salvar agora") que grava um
 * backup na pasta do Drive escolhida pelo usuário. Usa exatamente o mesmo
 * gerador de documento do backup manual — só muda o destino.
 */
class AutoBackupWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as? GymFiikApplication)?.container
            ?: return Result.failure()
        val settings = container.autoBackupPreferences

        val password = try {
            container.backupPasswordVault.readPassword()
        } catch (e: Exception) {
            settings.recordRun(AutoBackupRun(System.currentTimeMillis(), "", AutoBackupOutcome.FAILED))
            return Result.failure()
        }

        val executor = AutoBackupExecutor(
            settings = settings,
            passwordProvider = { password },
            folderFactory = { uri ->
                SafBackupFolder(Uri.parse(uri), applicationContext.contentResolver)
            },
            buildDocument = container.backupManager::buildBackupDocument,
        )
        val run = executor.execute()
        if (run.outcome != AutoBackupOutcome.SKIPPED) settings.recordRun(run)

        return when (run.outcome) {
            AutoBackupOutcome.SUCCESS,
            AutoBackupOutcome.SKIPPED,
            -> Result.success()
            AutoBackupOutcome.PERMISSION_LOST -> Result.failure()
            AutoBackupOutcome.FAILED ->
                if (runAttemptCount < MAX_ATTEMPTS) Result.retry() else Result.failure()
        }
    }

    private companion object {
        const val MAX_ATTEMPTS = 3
    }
}
