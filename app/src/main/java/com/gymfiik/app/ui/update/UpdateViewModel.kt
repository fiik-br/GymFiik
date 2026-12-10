package com.gymfiik.app.ui.update

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.gymfiik.app.GymFiikApplication
import com.gymfiik.app.data.update.ApkDownloader
import com.gymfiik.app.data.update.ApkInstaller
import com.gymfiik.app.data.update.CachedUpdate
import com.gymfiik.app.data.update.UpdateCheckOutcome
import com.gymfiik.app.data.update.UpdateManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Estado do download/instalação acionado pelo mini-aviso. */
data class UpdateDownloadState(
    val downloading: Boolean = false,
    val progress: Float? = null,
    val error: String? = null,
    val needsInstallPermission: Boolean = false,
)

/**
 * Estado da verificação de atualizações: o mini-aviso dentro do app e
 * a seção em Configurações compartilham o mesmo [UpdateManager].
 * A checagem automática é silenciosa em falha; a manual vira mensagem.
 */
class UpdateViewModel(
    application: Application,
    private val manager: UpdateManager,
    private val downloader: ApkDownloader,
    private val installer: ApkInstaller,
) : AndroidViewModel(application) {

    val updateToShow: StateFlow<CachedUpdate?> = manager.updateToShow
    val availableUpdate: StateFlow<CachedUpdate?> = manager.availableUpdate
    val checksEnabled: StateFlow<Boolean> = manager.checksEnabled
    val checksPerDay: StateFlow<Int> = manager.checksPerDay
    val lastCheckAt: StateFlow<Long> = manager.lastCheckAt

    private val _downloadState = MutableStateFlow(UpdateDownloadState())
    val downloadState: StateFlow<UpdateDownloadState> = _downloadState.asStateFlow()

    private val _manualMessage = MutableStateFlow<String?>(null)
    val manualMessage: StateFlow<String?> = _manualMessage.asStateFlow()

    private var downloadJob: Job? = null

    /** 1x ao abrir (o manager aplica o throttle de 24h). */
    fun checkOnOpen() {
        viewModelScope.launch {
            try {
                manager.checkOnOpen()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Automática: sem rede/sem resposta, apenas não avisa.
            }
        }
    }

    fun setEnabled(enabled: Boolean) {
        viewModelScope.launch { manager.setEnabled(enabled) }
    }

    fun setChecksPerDay(perDay: Int) {
        viewModelScope.launch { manager.setChecksPerDay(perDay) }
    }

    fun checkNowManually() {
        viewModelScope.launch {
            val outcome = try {
                manager.checkNow(force = true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                UpdateCheckOutcome.Failed(e.javaClass.simpleName)
            }
            _manualMessage.value = when (outcome) {
                UpdateCheckOutcome.Disabled -> "Verificação de atualizações desativada."
                UpdateCheckOutcome.Throttled -> "Verificação feita há pouco. Tente de novo mais tarde."
                is UpdateCheckOutcome.Available -> "Nova versão ${outcome.update.versionName} disponível!"
                UpdateCheckOutcome.UpToDate -> "Você já está na versão mais recente."
                is UpdateCheckOutcome.Failed ->
                    "Não foi possível verificar agora (${outcome.detail}). " +
                        "Confira a internet e tente de novo."
            }
        }
    }

    fun consumeManualMessage() {
        _manualMessage.value = null
    }

    fun dismissCurrent() {
        val version = updateToShow.value?.versionName ?: return
        viewModelScope.launch { manager.dismiss(version) }
    }

    fun downloadAndInstall() {
        val update = updateToShow.value ?: availableUpdate.value ?: return
        if (downloadJob?.isActive == true) return
        if (!installer.canInstall()) {
            _downloadState.value = UpdateDownloadState(needsInstallPermission = true)
            return
        }
        downloadJob = viewModelScope.launch {
            _downloadState.value = UpdateDownloadState(downloading = true, progress = 0f)
            try {
                val file = downloader.download(update) { progress ->
                    _downloadState.value = UpdateDownloadState(downloading = true, progress = progress)
                }
                _downloadState.value = UpdateDownloadState(progress = 1f)
                installer.install(file)
            } catch (e: CancellationException) {
                _downloadState.value = UpdateDownloadState()
                throw e
            } catch (e: Exception) {
                _downloadState.value = UpdateDownloadState(
                    error = "Não foi possível baixar a atualização (${e.javaClass.simpleName}). " +
                        "Confira a internet e tente de novo.",
                )
            }
        }
    }

    fun cancelDownload() {
        downloadJob?.cancel()
    }

    fun consumeDownloadError() {
        _downloadState.value = UpdateDownloadState()
    }

    fun openInstallPermissionSettings() {
        installer.openInstallPermissionSettings()
        _downloadState.value = UpdateDownloadState()
    }

    fun dismissInstallPermission() {
        _downloadState.value = UpdateDownloadState()
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = checkNotNull(this[AndroidViewModelFactory.APPLICATION_KEY])
                    as Application
                val container = (application as GymFiikApplication).container
                UpdateViewModel(
                    application = application,
                    manager = container.updateManager,
                    downloader = ApkDownloader(application),
                    installer = ApkInstaller(application),
                )
            }
        }
    }
}
