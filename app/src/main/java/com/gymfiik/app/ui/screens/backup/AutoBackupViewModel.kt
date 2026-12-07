package com.gymfiik.app.ui.screens.backup

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.gymfiik.app.GymFiikApplication
import com.gymfiik.app.data.backup.AutoBackupFiles
import com.gymfiik.app.data.backup.AutoBackupOutcome
import com.gymfiik.app.data.backup.AutoBackupPasswordStore
import com.gymfiik.app.data.backup.AutoBackupScheduler
import com.gymfiik.app.data.backup.AutoBackupSettingsStore
import com.gymfiik.app.data.backup.BackupPasswordPolicy
import com.gymfiik.app.ui.components.formatDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AutoBackupUiState(
    val enabled: Boolean = false,
    val folderUri: String? = null,
    val folderLabel: String? = null,
    val intervalDays: Int = 7,
    val hasPassword: Boolean = false,
    val lastRunLabel: String? = null,
    val message: String? = null,
    val isError: Boolean = false,
)

/** Rótulo legível do intervalo escolhido. */
internal fun autoBackupIntervalLabel(days: Int): String = when (days) {
    1 -> "Todo dia"
    3 -> "A cada 3 dias"
    else -> "A cada semana"
}

private fun outcomeLabel(outcome: AutoBackupOutcome): String = when (outcome) {
    AutoBackupOutcome.SUCCESS -> "salvo"
    AutoBackupOutcome.FAILED -> "falhou"
    AutoBackupOutcome.PERMISSION_LOST -> "pasta sem permissão"
    AutoBackupOutcome.SKIPPED -> "não executado"
}

/**
 * Estado da tela de backup automático. A senha nunca aparece na UI depois de
 * digitada: só o fato de existir no cofre. A pasta é uma URI persistente do
 * SAF — o app não guarda credenciais do Google. (INTERNET só é usada na
 * verificação de atualizações das releases.)
 */
class AutoBackupViewModel(
    private val application: Application,
    private val settings: AutoBackupSettingsStore,
    private val passwords: AutoBackupPasswordStore,
    private val scheduler: AutoBackupScheduler,
) : ViewModel() {

    private val hasPassword = MutableStateFlow(false)
    private val notice = MutableStateFlow<Pair<String, Boolean>?>(null)

    val state: StateFlow<AutoBackupUiState> = combine(
        settings.config,
        settings.lastRun,
        hasPassword,
        notice,
    ) { config, lastRun, passwordReady, message ->
        AutoBackupUiState(
            enabled = config.enabled,
            folderUri = config.folderUri,
            folderLabel = config.folderUri?.let(::folderLabel),
            intervalDays = config.intervalDays,
            hasPassword = passwordReady,
            lastRunLabel = lastRun?.let { run ->
                val outcome = outcomeLabel(run.outcome)
                val file = run.fileName.takeIf { it.isNotBlank() }?.let { " · $it" } ?: ""
                val detail = run.detail?.takeIf { it.isNotBlank() }?.let { " · $it" } ?: ""
                "${formatDateTime(run.at)} — $outcome$file$detail"
            },
            message = message?.first,
            isError = message?.second ?: false,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AutoBackupUiState())

    init {
        viewModelScope.launch(Dispatchers.IO) {
            hasPassword.value = passwords.hasPassword()
        }
    }

    fun setEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val config = withContext(Dispatchers.IO) { settings.snapshot() }
            if (enabled && (config.folderUri.isNullOrBlank() || !passwordReady())) {
                notice.value = "Escolha a pasta e defina a senha antes de ativar." to true
                return@launch
            }
            withContext(Dispatchers.IO) { settings.setEnabled(enabled) }
            if (enabled) scheduler.schedule(config.intervalDays) else scheduler.cancel()
            notice.value = if (enabled) {
                "Backup automático ativado." to false
            } else {
                "Backup automático desativado." to false
            }
        }
    }

    /** SAF devolveu a árvore escolhida: guarda a permissão persistente. */
    fun onFolderSelected(uri: Uri?) {
        if (uri == null) return
        try {
            application.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
        } catch (e: SecurityException) {
            notice.value = "Este provedor não permite guardar a pasta. Escolha outra." to true
            return
        }
        viewModelScope.launch {
            withContext(Dispatchers.IO) { settings.setFolderUri(uri.toString()) }
            notice.value = "Pasta escolhida: ${folderLabel(uri.toString())}" to false
        }
    }

    fun setIntervalDays(days: Int) {
        viewModelScope.launch {
            val enabled = withContext(Dispatchers.IO) {
                settings.setIntervalDays(days)
                settings.snapshot().enabled
            }
            if (enabled) scheduler.schedule(days)
            notice.value = "Frequência: ${autoBackupIntervalLabel(days)}." to false
        }
    }

    fun setPassword(password: String, confirm: String) {
        BackupPasswordPolicy.validate(password)?.let { problem ->
            notice.value = problem to true
            return
        }
        if (password != confirm) {
            notice.value = "As senhas não conferem." to true
            return
        }
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val chars = password.toCharArray()
                try {
                    passwords.setPassword(chars)
                } finally {
                    chars.fill('\u0000')
                }
            }
            hasPassword.value = true
            notice.value = "Senha guardada no cofre do aparelho." to false
        }
    }

    fun clearPassword() {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    passwords.clear()
                    settings.setEnabled(false)
                }
            } catch (e: Exception) {
                notice.value = "Não foi possível remover a senha." to true
                return@launch
            }
            scheduler.cancel()
            hasPassword.value = false
            notice.value = "Senha removida; backup automático desativado." to false
        }
    }

    fun runNow() {
        viewModelScope.launch {
            val config = withContext(Dispatchers.IO) { settings.snapshot() }
            when {
                !config.enabled -> notice.value = "Ative o backup automático primeiro." to true
                config.folderUri.isNullOrBlank() -> notice.value = "Escolha a pasta do Drive." to true
                !passwordReady() -> notice.value = "Defina a senha do backup." to true
                else -> {
                    scheduler.runNow()
                    notice.value = "Backup agendado. O resultado aparece em \"Último backup\"." to false
                }
            }
        }
    }

    fun consumeMessage() {
        notice.value = null
    }

    private suspend fun passwordReady(): Boolean = withContext(Dispatchers.IO) {
        passwords.hasPassword()
    }

    private fun folderLabel(uri: String): String {
        val id = runCatching { DocumentsContract.getTreeDocumentId(Uri.parse(uri)) }.getOrDefault("")
        return AutoBackupFiles.folderLabel(id)
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = checkNotNull(this[AndroidViewModelFactory.APPLICATION_KEY])
                    as Application
                val container = (application as GymFiikApplication).container
                AutoBackupViewModel(
                    application = application,
                    settings = container.autoBackupPreferences,
                    passwords = container.backupPasswordVault,
                    scheduler = container.autoBackupScheduler,
                )
            }
        }
    }
}
