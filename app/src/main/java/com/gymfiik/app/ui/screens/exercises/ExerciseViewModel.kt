package com.gymfiik.app.ui.screens.exercises

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.gymfiik.app.GymFiikApplication
import com.gymfiik.app.domain.model.Exercise
import com.gymfiik.app.domain.model.validateExerciseInput
import com.gymfiik.app.media.ExerciseImageStore
import com.gymfiik.app.repository.ExerciseRepository
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Editable state of the exercise form. `photoAtLoad` keeps the path that
 * the persisted row had when the form was opened so a successful save can
 * delete exactly the file that was replaced/removed — never a file that is
 * still the exercise's current photo (e.g. when the save itself failed).
 */
data class ExerciseFormState(
    val loaded: Boolean = false,
    val id: Long = 0,
    val name: String = "",
    val primaryMuscleGroup: String = "",
    val equipment: String = "",
    val notes: String = "",
    val photoPath: String? = null,
    val photoAtLoad: String? = null,
    val nameError: String? = null,
    val photoError: String? = null,
    val saveError: String? = null,
    val saving: Boolean = false,
    val saved: Boolean = false,
)

/**
 * ViewModel of the exercise catalog flow (list, form and photos). The same
 * class backs both destinations, each navigation entry getting its own
 * instance: the list uses [exercises] + [deactivate], the form uses
 * [formState] + the load/save/photo actions. All Room access goes through
 * [ExerciseRepository]; all photo IO through [ExerciseImageStore].
 *
 * Photo policy (spec): chosen/captured images are copied into internal
 * storage immediately (picker read grants are short-lived), the persisted
 * `photoUri` keeps only that local path, and replacing/removing a photo
 * deletes the previous *stored* file only after a successful save.
 */
class ExerciseViewModel(
    private val repository: ExerciseRepository,
    private val imageStore: ExerciseImageStore,
) : ViewModel() {

    /** Active catalog ordered by name; empty list until the first emission. */
    val exercises: StateFlow<List<Exercise>> = repository.observeActiveExercises()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _formState = MutableStateFlow(ExerciseFormState())
    val formState: StateFlow<ExerciseFormState> = _formState.asStateFlow()

    private val _listError = MutableStateFlow<String?>(null)
    val listError: StateFlow<String?> = _listError.asStateFlow()

    /** Staging path of an in-flight camera capture, null when none. */
    private var captureStagingPath: String? = null

    /**
     * Loads the form for [exerciseId]; `0` resets it for a new exercise.
     * Idempotent for the same id so recompositions (config changes) never
     * clobber what the user is typing.
     */
    fun load(exerciseId: Long) {
        val current = _formState.value
        if (current.loaded && current.id == exerciseId) return
        if (exerciseId == 0L) {
            _formState.value = ExerciseFormState(loaded = true)
            return
        }
        viewModelScope.launch {
            val exercise = repository.getExerciseById(exerciseId)
            _formState.value = if (exercise == null) {
                ExerciseFormState(loaded = true, saveError = "Exercício não encontrado")
            } else {
                ExerciseFormState(
                    loaded = true,
                    id = exercise.id,
                    name = exercise.name,
                    primaryMuscleGroup = exercise.primaryMuscleGroup.orEmpty(),
                    equipment = exercise.equipment.orEmpty(),
                    notes = exercise.notes.orEmpty(),
                    photoPath = exercise.photoUri,
                    photoAtLoad = exercise.photoUri,
                )
            }
        }
    }

    fun updateName(value: String) = _formState.update { it.copy(name = value, nameError = null) }

    fun updateMuscleGroup(value: String) = _formState.update { it.copy(primaryMuscleGroup = value) }

    fun updateEquipment(value: String) = _formState.update { it.copy(equipment = value) }

    fun updateNotes(value: String) = _formState.update { it.copy(notes = value) }

    /**
     * Prepares the staging file the external camera app should write to.
     *
     * @return the shareable [Uri] for the camera intent, or null when the
     * staging area cannot be created (the form stays untouched).
     */
    fun prepareCapture(): Uri? {
        return try {
            val staging = imageStore.newCaptureStagingFile()
            captureStagingPath = staging.absolutePath
            imageStore.shareableUriFor(staging)
        } catch (e: IOException) {
            null
        }
    }

    /**
     * Camera result: on success the staged capture is copied into internal
     * storage and becomes the pending photo; on failure/cancel the staging
     * file is discarded and the form keeps all typed data (spec: "se câmera
     * falhar, manter formulário e permitir nova tentativa").
     */
    fun onCaptureResult(success: Boolean) {
        val stagingPath = captureStagingPath ?: return
        captureStagingPath = null
        if (success && File(stagingPath).isFile) {
            attachPhoto(Uri.fromFile(File(stagingPath)), stagingPath)
        } else {
            viewModelScope.launch { deleteFile(stagingPath) }
        }
    }

    /** Gallery result: copies the picked image into internal storage. */
    fun onGalleryResult(uri: Uri) {
        attachPhoto(uri, stagingPath = null)
    }

    /** Removes the pending photo; the previously stored file (if any) is only deleted on save. */
    fun removePhoto() {
        val state = _formState.value
        val pending = state.photoPath ?: return
        // An unsaved intermediate is never referenced anywhere — drop it now.
        if (pending != state.photoAtLoad) viewModelScope.launch { deleteFile(pending) }
        _formState.update { it.copy(photoPath = null, photoError = null) }
    }

    /**
     * Validates the name (spec: "nome obrigatório") and saves through the
     * repository. Blank optional fields are persisted as null. On success
     * signals [ExerciseFormState.saved] so the screen can navigate back;
     * on failure records a message and keeps everything the user typed.
     */
    fun save() {
        val state = _formState.value
        if (state.saving) return
        val validation = validateExerciseInput(state.name)
        if (!validation.valid) {
            _formState.update { it.copy(nameError = validation.message) }
            return
        }
        _formState.update { it.copy(saving = true, saveError = null) }
        viewModelScope.launch {
            try {
                repository.saveExercise(
                    Exercise(
                        id = state.id,
                        name = state.name.trim(),
                        primaryMuscleGroup = state.primaryMuscleGroup.trim().ifBlank { null },
                        equipment = state.equipment.trim().ifBlank { null },
                        notes = state.notes.trim().ifBlank { null },
                        photoUri = state.photoPath,
                    )
                )
                // The replaced/removed original file can only be deleted now.
                val original = state.photoAtLoad
                if (original != null && original != state.photoPath) deleteFile(original)
                _formState.update { it.copy(saving = false, saved = true) }
            } catch (e: IllegalArgumentException) {
                _formState.update { it.copy(saving = false, saveError = e.message ?: "Exercício inválido") }
            } catch (e: Exception) {
                _formState.update { it.copy(saving = false, saveError = "Erro ao salvar o exercício") }
            }
        }
    }

    /**
     * Soft delete: deactivates the exercise so history keeps its references
     * (spec rule — exercises are never physically deleted). Failures are
     * surfaced through [listError] for the list screen to show.
     */
    fun deactivate(exerciseId: Long) {
        viewModelScope.launch {
            try {
                repository.deactivateExercise(exerciseId)
            } catch (e: IllegalArgumentException) {
                _listError.value = e.message ?: "Exercício não encontrado"
            } catch (e: Exception) {
                _listError.value = "Erro ao desativar o exercício"
            }
        }
    }

    fun clearListError() {
        _listError.value = null
    }

    private fun attachPhoto(source: Uri, stagingPath: String?) {
        viewModelScope.launch {
            try {
                val newPath = withContext(Dispatchers.IO) { imageStore.copyToInternalStorage(source) }
                val pending = _formState.value.photoPath
                // The user replaced an unsaved pick — that file is orphaned now.
                if (pending != null && pending != _formState.value.photoAtLoad && pending != newPath) {
                    deleteFile(pending)
                }
                _formState.update { it.copy(photoPath = newPath, photoError = null) }
            } catch (e: IOException) {
                _formState.update { it.copy(photoError = "Não foi possível carregar a imagem") }
            } finally {
                stagingPath?.let { deleteFile(it) }
            }
        }
    }

    private suspend fun deleteFile(path: String) {
        withContext(Dispatchers.IO) { imageStore.deleteIfExists(path) }
    }

    companion object {
        /**
         * Builds the ViewModel from the [GymFiikApplication] container —
         * the only wiring the app needs instead of a DI framework.
         */
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = checkNotNull(this[AndroidViewModelFactory.APPLICATION_KEY])
                val container = (application as GymFiikApplication).container
                ExerciseViewModel(container.exerciseRepository, container.exerciseImageStore)
            }
        }
    }
}
