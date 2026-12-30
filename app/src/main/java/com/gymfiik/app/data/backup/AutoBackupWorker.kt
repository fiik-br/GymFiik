package com.gymfiik.app.data.backup

import android.content.Context
import androidx.core.net.toUri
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

        // Nada a fazer (sem configuração completa): nem sequer ler o cofre.
        if (!settings.snapshot().enabled) return Result.success()

        var password: CharArray? = null
        return try {
            password = try {
                container.backupPasswordVault.readPassword()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                settings.recordRun(
                    AutoBackupRun(
                        System.currentTimeMillis(),
                        "",
                        AutoBackupOutcome.FAILED,
                        e.javaClass.simpleName,
                    ),
                )
                return Result.failure()
            }
            val secret = password
            if (secret == null) {
                return Result.success()
            }

            val executor = AutoBackupExecutor(
                settings = settings,
                passwordProvider = { secret },
                folderFactory = { uri ->
                    SafBackupFolder(uri.toUri(), applicationContext.contentResolver)
                },
                buildDocument = container.backupManager::buildBackupDocument,
            )
            val run = executor.execute()
            if (run.outcome != AutoBackupOutcome.SKIPPED) settings.recordRun(run)

            when (run.outcome) {
                AutoBackupOutcome.SUCCESS,
                AutoBackupOutcome.SKIPPED,
                -> Result.success()
                AutoBackupOutcome.PERMISSION_LOST -> Result.failure()
                AutoBackupOutcome.FAILED ->
                    if (runAttemptCount < MAX_ATTEMPTS) Result.retry() else Result.failure()
            }
        } finally {
            password?.fill('\u0000')
        }
    }

    private companion object {
        const val MAX_ATTEMPTS = 3
    }
}
