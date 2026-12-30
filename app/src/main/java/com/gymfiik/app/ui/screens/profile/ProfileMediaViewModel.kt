package com.gymfiik.app.ui.screens.profile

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
import com.gymfiik.app.media.ProfileImageKind
import com.gymfiik.app.media.ProfileImageStore
import com.gymfiik.app.repository.SettingsRepository
import com.gymfiik.app.ui.util.localizedString
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ProfileMediaUiState(
    val busy: Boolean = false,
    val error: String? = null,
    val selectedPhotoPath: String? = null,
    val selectedBannerPath: String? = null,
)

class ProfileMediaViewModel(
    private val imageStore: ProfileImageStore,
    private val settingsRepository: SettingsRepository,
    private val application: Application? = null,
) : ViewModel() {

    private val busy = MutableStateFlow(false)
    private val error = MutableStateFlow<String?>(null)

    val state: StateFlow<ProfileMediaUiState> = combine(
        settingsRepository.profilePhotoPath,
        settingsRepository.profileBannerPath,
        busy,
        error,
    ) { photoPath, bannerPath, isBusy, errorMessage ->
        ProfileMediaUiState(
            busy = isBusy,
            error = errorMessage,
            selectedPhotoPath = photoPath,
            selectedBannerPath = bannerPath,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileMediaUiState())

    fun select(uri: Uri, kind: ProfileImageKind) {
        viewModelScope.launch {
            busy.value = true
            error.value = null
            try {
                withContext(Dispatchers.IO) {
                    val previousPath = path(kind).first()
                    val newPath = imageStore.importImage(uri, kind)
                    try {
                        setPath(kind, newPath)
                    } catch (e: Exception) {
                        imageStore.delete(newPath)
                        throw e
                    }
                    previousPath?.let(imageStore::delete)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error.value = e.message ?: application.localizedString(
                    R.string.profile_media_error_update,
                    "Não foi possível atualizar a imagem",
                )
            } finally {
                busy.value = false
            }
        }
    }

    fun remove(kind: ProfileImageKind) {
        viewModelScope.launch {
            busy.value = true
            error.value = null
            try {
                withContext(Dispatchers.IO) {
                    val path = path(kind).first()
                    setPath(kind, null)
                    path?.let(imageStore::delete)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error.value = e.message ?: application.localizedString(
                    R.string.profile_media_error_remove,
                    "Não foi possível remover a imagem",
                )
            } finally {
                busy.value = false
            }
        }
    }

    private fun path(kind: ProfileImageKind): Flow<String?> = when (kind) {
        ProfileImageKind.PHOTO -> settingsRepository.profilePhotoPath
        ProfileImageKind.BANNER -> settingsRepository.profileBannerPath
    }

    private suspend fun setPath(kind: ProfileImageKind, path: String?) = when (kind) {
        ProfileImageKind.PHOTO -> settingsRepository.setProfilePhotoPath(path)
        ProfileImageKind.BANNER -> settingsRepository.setProfileBannerPath(path)
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = checkNotNull(this[AndroidViewModelFactory.APPLICATION_KEY])
                val container = (application as GymFiikApplication).container
                ProfileMediaViewModel(
                    container.profileImageStore,
                    container.settingsRepository,
                    application as Application,
                )
            }
        }
    }
}
