package com.gymfiik.app.data.backup

import kotlinx.coroutines.flow.Flow

/** Configuração persistida do backup automático. */
data class AutoBackupConfig(
    val enabled: Boolean = false,
    val folderUri: String? = null,
    val intervalDays: Int = DEFAULT_INTERVAL_DAYS,
) {
    companion object {
        const val DEFAULT_INTERVAL_DAYS = 7
        val INTERVAL_OPTIONS = listOf(1, 3, 7)
    }
}

/** Resultado de uma execução do backup automático. */
enum class AutoBackupOutcome {
    SUCCESS,
    FAILED,
    /** A permissão persistente da pasta expirou: o app desliga o automático. */
    PERMISSION_LOST,
    /** Sem configuração completa: nada foi feito (não é um erro). */
    SKIPPED,
}

data class AutoBackupRun(
    val at: Long,
    val fileName: String,
    val outcome: AutoBackupOutcome,
    /** Causa honesta da falha (tipo + mensagem), quando aplicável. */
    val detail: String? = null,
)

/**
 * Configuração e histórico do backup automático. A interface mantém a
 * lógica de agendamento testável sem depender do DataStore do Android.
 */
interface AutoBackupSettingsStore {
    val config: Flow<AutoBackupConfig>
    val lastRun: Flow<AutoBackupRun?>

    suspend fun snapshot(): AutoBackupConfig
    suspend fun setEnabled(enabled: Boolean)
    suspend fun setFolderUri(uri: String?)
    suspend fun setIntervalDays(days: Int)
    suspend fun recordRun(run: AutoBackupRun)
}
