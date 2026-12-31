package com.gymfiik.app.ui.screens.backup

import android.app.Application
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.gymfiik.app.GymFiikApplication
import com.gymfiik.app.R
import com.gymfiik.app.ui.util.GymLog
import com.gymfiik.app.ui.util.localizedString
import com.gymfiik.app.data.backup.BackupPayload
import com.gymfiik.app.data.backup.BackupManager
import com.gymfiik.app.data.backup.BackupPasswordPolicy
import com.gymfiik.app.data.backup.BackupPhotoUnavailableException
import com.gymfiik.app.data.backup.BackupShareStore
import com.gymfiik.app.data.backup.BackupTooLargeException
import com.gymfiik.app.data.backup.CorruptBackupException
import com.gymfiik.app.data.backup.InvalidBackupPasswordException
import com.gymfiik.app.data.backup.RestoreSummary
import com.gymfiik.app.data.backup.readAtMost
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** A validated backup waiting for the user's explicit confirmation. */
data class PendingRestore(
    val payload: BackupPayload,
    val sessions: Int,
    val templates: Int,
    val metrics: Int,
    val photos: Int,
)

/** Which long operation is running, so each button shows only its own busy state. */
enum class BackupOperation { GENERATE, SAVE, READ, VALIDATE, RESTORE }

data class BackupUiState(
    /** Which long operation is running; null when idle. */
    val busyOperation: BackupOperation? = null,
    /** Error/notice text under the section that caused it (null = none). */
    val message: String? = null,
    val isError: Boolean = false,
    /** Which section [message] belongs to (export or import). */
    val messageFromImport: Boolean = false,
    /** Export side: document ready to be saved (SAF picker follows). */
    val readyBackup: ByteArray? = null,
    val suggestedFileName: String = "gymfiik-backup.gfk",
    /** Cache copy available for the share intent after a successful save. */
    val shareableFile: File? = null,
    val savedMessage: String? = null,
    /** Import side: file bytes loaded, waiting for the password. */
    val documentLoaded: Boolean = false,
    val importBytes: ByteArray? = null,
    /** Import side: decrypted payload waiting for the confirm dialog. */
    val pendingRestore: PendingRestore? = null,
    val restoredMessage: String? = null,
)

/**
 * Backup screen state: builds/encrypts on export, decrypts on import
 * and applies the replace-all restore only after the user confirms.
 * All heavy work runs on Dispatchers.IO; the screen only renders state.
 *
 * Security rules applied here: new passwords follow
 * [BackupPasswordPolicy]; the imported document has a hard size cap
 * ([readAtMost]) so a malicious share cannot exhaust memory; the
 * password copy in a [CharArray] is wiped after use; and the UI only
 * ever receives generic failure messages (the cause stays in Logcat).
 */
class BackupViewModel(
    private val application: Application,
    private val backupManager: BackupManager,
    private val backupShareStore: BackupShareStore,
    private val settingsRepository: com.gymfiik.app.repository.SettingsRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(BackupUiState())
    val state: StateFlow<BackupUiState> = _state.asStateFlow()

    /** Generates the encrypted document; the screen follows with the SAF picker. */
    fun export(password: String, confirmPassword: String) {
        BackupPasswordPolicy.validate(password)?.let {
            val problem = if (password.length < BackupPasswordPolicy.MIN_LENGTH) {
                application.localizedString(
                    R.string.backup_password_too_short,
                    "A senha precisa ter pelo menos %1\$d caracteres.",
                    BackupPasswordPolicy.MIN_LENGTH,
                )
            } else {
                application.localizedString(
                    R.string.backup_password_too_long,
                    "A senha pode ter no máximo %1\$d caracteres.",
                    BackupPasswordPolicy.MAX_LENGTH,
                )
            }
            _state.value = _state.value.copy(
                message = problem,
                isError = true,
                messageFromImport = false,
            )
            return
        }
        if (password != confirmPassword) {
            _state.value = _state.value.copy(
                message = application.localizedString(
                    R.string.backup_passwords_mismatch,
                    "As senhas não conferem.",
                ),
                isError = true,
                messageFromImport = false,
            )
            return
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(busyOperation = BackupOperation.GENERATE, message = null, isError = false, messageFromImport = false)
            val passwordChars = password.toCharArray()
            try {
                val bytes = backupManager.buildBackupDocument(passwordChars)
                _state.value = _state.value.copy(
                    busyOperation = null,
                    readyBackup = bytes,
                    suggestedFileName = "gymfiik-backup-${LocalDate.now()}.gfk",
                )
            } catch (e: BackupTooLargeException) {
                _state.value = _state.value.copy(
                    busyOperation = null,
                    message = application.localizedString(
                        R.string.backup_error_too_large,
                        "O backup excede o limite de 32 MiB. Remova algumas fotos e tente novamente.",
                    ),
                    isError = true,
                    messageFromImport = false,
                )
            } catch (e: BackupPhotoUnavailableException) {
                _state.value = _state.value.copy(
                    busyOperation = null,
                    message = application.localizedString(
                        R.string.backup_error_photo_unavailable,
                        "Uma foto referenciada não pôde ser lida. Substitua ou remova a foto e tente novamente.",
                    ),
                    isError = true,
                    messageFromImport = false,
                )
            } catch (e: CorruptBackupException) {
                _state.value = _state.value.copy(
                    busyOperation = null,
                    message = application.localizedString(
                        R.string.backup_error_corrupt_local,
                        "Há dados locais inválidos que impedem um backup íntegro.",
                    ),
                    isError = true,
                    messageFromImport = false,
                )
            } catch (e: Exception) {
                GymLog.e(application, TAG, R.string.log_backup_generate, "Falha ao gerar o backup", e)
                _state.value = _state.value.copy(
                    busyOperation = null,
                    message = application.localizedString(
                        R.string.backup_error_generate,
                        "Não foi possível gerar o backup.",
                    ),
                    isError = true,
                    messageFromImport = false,
                )
            } finally {
                passwordChars.fill('\u0000')
            }
        }
    }

    /** SAF "create document" returned a uri: write the document there. */
    fun writeTo(uri: Uri?) {
        val bytes = _state.value.readyBackup ?: return
        if (uri == null) {
            // User cancelled the picker: keep the document, allow retry.
            _state.value = _state.value.copy(readyBackup = bytes)
            return
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(busyOperation = BackupOperation.SAVE)
            try {
                withContext(Dispatchers.IO) {
                    application.contentResolver.openOutputStream(uri, "wt")?.use { output ->
                        output.write(bytes)
                    } ?: throw IllegalStateException("não foi possível abrir o local escolhido")
                    // Cache copy for the share intent. BackupShareStore
                    // prunes stale copies before writing the new one.
                    val shareFile = backupShareStore.prepare(_state.value.suggestedFileName)
                    shareFile.writeBytes(bytes)
                    // Marca o backup manual para o aviso de backup atrasado.
                    settingsRepository.setLastBackupAt(System.currentTimeMillis())
                    _state.value = _state.value.copy(shareableFile = shareFile)
                }
                _state.value = _state.value.copy(
                    busyOperation = null,
                    readyBackup = null,
                    savedMessage = application.localizedString(
                        R.string.backup_saved_message,
                        "Backup salvo. Guarde a senha: sem ela o arquivo não abre.",
                    ),
                )
            } catch (e: Exception) {
                GymLog.e(application, TAG, R.string.log_backup_save, "Falha ao salvar o backup", e)
                _state.value = _state.value.copy(
                    busyOperation = null,
                    message = application.localizedString(
                        R.string.backup_error_save,
                        "Não foi possível salvar o backup.",
                    ),
                    isError = true,
                    messageFromImport = false,
                )
            }
        }
    }

    /** SAF "open document" returned a uri: read the document for import. */
    fun loadDocument(uri: Uri?) {
        if (uri == null) return
        viewModelScope.launch {
            _state.value = _state.value.copy(
                busyOperation = BackupOperation.READ,
                message = null,
                isError = false,
                messageFromImport = true,
                documentLoaded = false,
                importBytes = null,
                pendingRestore = null,
                restoredMessage = null,
            )
            try {
                val bytes = withContext(Dispatchers.IO) {
                    application.contentResolver.openInputStream(uri)?.use { it.readAtMost() }
                        ?: throw IllegalStateException("não foi possível abrir o arquivo")
                }
                _state.value = _state.value.copy(
                    busyOperation = null,
                    documentLoaded = true,
                    importBytes = bytes,
                    pendingRestore = null,
                    restoredMessage = null,
                    message = application.localizedString(
                        R.string.backup_loaded_message,
                        "Arquivo carregado. Digite a senha dele para continuar.",
                    ),
                )
            } catch (e: BackupTooLargeException) {
                GymLog.e(application, TAG, R.string.log_backup_size, "Backup recusado por tamanho", e)
                _state.value = _state.value.copy(
                    busyOperation = null,
                    message = application.localizedString(
                        R.string.backup_error_file_too_large,
                        "O arquivo é grande demais para ser um backup do GymFiik.",
                    ),
                    isError = true,
                    messageFromImport = true,
                )
            } catch (e: Exception) {
                GymLog.e(application, TAG, R.string.log_backup_read, "Falha ao ler o backup", e)
                _state.value = _state.value.copy(
                    busyOperation = null,
                    message = application.localizedString(
                        R.string.backup_error_read,
                        "Não foi possível ler o arquivo.",
                    ),
                    isError = true,
                    messageFromImport = true,
                )
            }
        }
    }

    /** Decrypts with the typed password; the confirm dialog follows. */
    fun validatePassword(password: String) {
        val bytes = _state.value.importBytes ?: return
        if (BackupPasswordPolicy.isTooLong(password)) {
            _state.value = _state.value.copy(
                message = application.localizedString(
                    R.string.backup_password_invalid,
                    "Senha inválida.",
                ),
                isError = true,
                messageFromImport = true,
            )
            return
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(busyOperation = BackupOperation.VALIDATE, message = null, isError = false, messageFromImport = true)
            val passwordChars = password.toCharArray()
            try {
                val payload = backupManager.decryptDocument(bytes, passwordChars)
                _state.value = _state.value.copy(
                    busyOperation = null,
                    pendingRestore = PendingRestore(
                        payload = payload,
                        sessions = payload.sessions.size,
                        templates = payload.templates.size,
                        metrics = payload.metrics.size,
                        photos = payload.photos.size,
                    ),
                )
            } catch (e: InvalidBackupPasswordException) {
                _state.value = _state.value.copy(
                    busyOperation = null,
                    message = application.localizedString(
                        R.string.backup_error_wrong_password,
                        "Senha incorreta ou arquivo corrompido.",
                    ),
                    isError = true,
                    messageFromImport = true,
                )
            } catch (e: CorruptBackupException) {
                _state.value = _state.value.copy(
                    busyOperation = null,
                    message = application.localizedString(
                        R.string.backup_error_not_backup,
                        "Este arquivo não é um backup do GymFiik.",
                    ),
                    isError = true,
                    messageFromImport = true,
                )
            } catch (e: Exception) {
                GymLog.e(application, TAG, R.string.log_backup_open, "Falha ao abrir o backup", e)
                _state.value = _state.value.copy(
                    busyOperation = null,
                    message = application.localizedString(
                        R.string.backup_error_open,
                        "Não foi possível abrir o backup.",
                    ),
                    isError = true,
                    messageFromImport = true,
                )
            } finally {
                passwordChars.fill('\u0000')
            }
        }
    }

    /** Confirmed: replace everything with the backup content. */
    fun applyRestore() {
        val pending = _state.value.pendingRestore ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(busyOperation = BackupOperation.RESTORE)
            try {
                val summary: RestoreSummary = backupManager.restorePayload(pending.payload)
                _state.value = _state.value.copy(
                    busyOperation = null,
                    pendingRestore = null,
                    importBytes = null,
                    documentLoaded = false,
                    restoredMessage = with(summary) {
                        buildString {
                            append(
                                application.localizedString(
                                    R.string.backup_restored_message,
                                    "Restaurado: %1\$d fichas, %2\$d treinos, %3\$d métricas e %4\$d fotos.",
                                    templates,
                                    sessions,
                                    metrics,
                                    photos,
                                )
                            )
                            if (!profileApplied) {
                                append(' ')
                                append(
                                    application.localizedString(
                                        R.string.backup_restore_photo_not_applied,
                                        "A foto de perfil não foi aplicada.",
                                    )
                                )
                            }
                            if (!accentApplied) {
                                append(' ')
                                append(
                                    application.localizedString(
                                        R.string.backup_restore_accent_not_applied,
                                        "A cor do app não foi aplicada.",
                                    )
                                )
                            }
                        }
                    },
                )
            } catch (e: Exception) {
                GymLog.e(application, TAG, R.string.log_backup_restore, "Falha ao restaurar o backup", e)
                _state.value = _state.value.copy(
                    busyOperation = null,
                    message = application.localizedString(
                        R.string.backup_error_restore,
                        "Não foi possível restaurar o backup.",
                    ),
                    isError = true,
                    messageFromImport = true,
                )
            }
        }
    }

    fun dismissRestore() {
        _state.value = _state.value.copy(pendingRestore = null)
    }

    fun consumeSavedMessage() {
        _state.value = _state.value.copy(savedMessage = null)
    }

    fun consumeRestoredMessage() {
        _state.value = _state.value.copy(restoredMessage = null)
    }

    companion object {
        private const val TAG = "BackupViewModel"

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = checkNotNull(this[AndroidViewModelFactory.APPLICATION_KEY])
                val app = application as GymFiikApplication
                BackupViewModel(
                    application = application as Application,
                    backupManager = app.container.backupManager,
                    backupShareStore = app.container.backupShareStore,
                    settingsRepository = app.container.settingsRepository,
                )
            }
        }
    }
}
