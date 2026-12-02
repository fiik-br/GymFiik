package com.gymfiik.app.data.backup

import java.time.LocalDate
import kotlinx.coroutines.CancellationException

/**
 * Executa um backup automático: gera o documento com o BackupManager já
 * existente, grava na pasta escolhida e remove os arquivos antigos além dos
 * 7 mais recentes. Toda a lógica é suspendível e roda fora da UI.
 *
 * A senha é lida do cofre do Keystore só durante a execução e apagada da
 * memória logo depois. Nenhum erro é engolido: o resultado diz se o agendamento
 * deve tentar de novo (FAILED), parar (PERMISSION_LOST) ou apenas seguir
 * (SKIPPED/SUCCESS).
 */
class AutoBackupExecutor(
    private val settings: AutoBackupSettingsStore,
    private val passwordProvider: () -> CharArray?,
    private val folderFactory: (String) -> BackupFolder,
    private val buildDocument: suspend (CharArray) -> ByteArray,
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val today: () -> LocalDate = { LocalDate.now() },
) {
    suspend fun execute(): AutoBackupRun {
        val config = settings.snapshot()
        val uri = config.folderUri
        var password: CharArray? = null
        return try {
            password = passwordProvider()
            val secret = password
            if (!config.enabled || uri.isNullOrBlank() || secret == null) {
                AutoBackupRun(clock(), "", AutoBackupOutcome.SKIPPED)
            } else {
                val folder = folderFactory(uri)
                val fileName = AutoBackupFiles.fileName(today())
                folder.write(fileName, buildDocument(secret))
                val obsolete = AutoBackupFiles.obsoleteNames(folder.listNames())
                for (name in obsolete) folder.delete(name)
                AutoBackupRun(clock(), fileName, AutoBackupOutcome.SUCCESS)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: SecurityException) {
            // Permissão persistente da árvore vencida/revogada: desliga para
            // não agendar um trabalho que sempre falharia.
            settings.setEnabled(false)
            AutoBackupRun(clock(), "", AutoBackupOutcome.PERMISSION_LOST, detail(e))
        } catch (e: Exception) {
            AutoBackupRun(clock(), "", AutoBackupOutcome.FAILED, detail(e))
        } finally {
            password?.fill('\u0000')
        }
    }

    private fun detail(e: Throwable): String =
        listOfNotNull(e.javaClass.simpleName, e.message?.take(200)).joinToString(": ")

    // Causa silenciosa nunca é aceitável: o `detail` acompanha o resultado,
    // a tela mostra o que houve e o backup pode ser tentado de novo.
}
