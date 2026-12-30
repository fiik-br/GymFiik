package com.gymfiik.app.ui.screens.exercises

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
import com.gymfiik.app.domain.model.Exercise
import com.gymfiik.app.domain.model.validateExerciseInput
import com.gymfiik.app.media.ExerciseImageStore
import com.gymfiik.app.repository.DeleteOutcome
import com.gymfiik.app.repository.ExerciseRepository
import com.gymfiik.app.ui.util.localizedString
import com.gymfiik.app.ui.util.localizedValidationMessage
import java.io.File
import java.io.IOException
import java.text.Normalizer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Filter of the exercise list: a free-text query on the exercise
 * name plus optional exact facets on muscle group and equipment
 * (the values come from the catalog itself, so free-text fields
 * still get usable filter chips).
 */
data class ExerciseListFilter(
    val query: String = "",
    val muscleGroup: String? = null,
    val equipment: String? = null,
) {
    /** Whether any facet is constraining the list. */
    val isActive: Boolean
        get() = query.isNotBlank() || muscleGroup != null || equipment != null
}

/**
 * Folds diacritics and lowercases, so a pt-BR search typed without
 * accents still matches ("triceps" finds "Tríceps").
 */
internal fun normalizeSearchText(text: String): String =
    Normalizer.normalize(text, Normalizer.Form.NFD)
        .replace("\\p{Mn}+".toRegex(), "")
        .lowercase()

/**
 * Chave de comparação de nomes do catálogo: aparamos bordas, dobramos
 * acentos, passamos a minúsculas e colapsamos espaços repetidos. Usada
 * para detectar duplicatas ao criar um exercício personalizado pelo
 * seletor da ficha — "  SUPINO   Réto " e "supino reto" são o mesmo nome.
 */
internal fun normalizedExerciseName(value: String): String =
    Normalizer.normalize(value.trim(), Normalizer.Form.NFD)
        .replace("\\p{Mn}+".toRegex(), "")
        .lowercase()
        .replace("\\s+".toRegex(), " ")

internal fun deleteOutcomeMessage(outcome: DeleteOutcome): String? =
    deleteOutcomeMessage(outcome, null)

internal fun deleteOutcomeMessage(outcome: DeleteOutcome, application: Application?): String? = when (outcome) {
    DeleteOutcome.DELETED -> application.localizedString(
        R.string.exercise_delete_custom_done,
        "Exercício personalizado excluído.",
    )
    DeleteOutcome.DEACTIVATED -> application.localizedString(
        R.string.exercise_delete_deactivated,
        "O exercício já foi usado em treinos e foi desativado.",
    )
    DeleteOutcome.NOT_ALLOWED -> null
}

/** Whether [exercise] passes [filter] (query and facets combine with AND). */
internal fun matchesExerciseFilter(
    exercise: Exercise,
    filter: ExerciseListFilter,
    localizedName: (String) -> String = { it },
): Boolean {
    val query = filter.query.trim()
    if (query.isNotEmpty()) {
        val needle = normalizeSearchText(query)
        val hitsRaw = normalizeSearchText(exercise.name).contains(needle)
        val hitsLocalized = localizedName(exercise.name) != exercise.name &&
            normalizeSearchText(localizedName(exercise.name)).contains(needle)
        if (!hitsRaw && !hitsLocalized) return false
    }
    if (filter.muscleGroup != null && exercise.primaryMuscleGroup != filter.muscleGroup) return false
    if (filter.equipment != null && exercise.equipment != filter.equipment) return false
    return true
}

/** The catalog narrowed by [filter], keeping the repository's name order. */
internal fun filterExercises(
    exercises: List<Exercise>,
    filter: ExerciseListFilter,
    localizedName: (String) -> String = { it },
): List<Exercise> = exercises.filter { matchesExerciseFilter(it, filter, localizedName) }

/**
 * Sorted, de-duplicated facet options for the filter chips; blank
 * and null values are dropped (they mean "not filled").
 */
internal fun distinctFilterOptions(values: List<String?>): List<String> =
    values.mapNotNull { it?.trim() }.filter { it.isNotEmpty() }.distinct().sorted()

/**
 * State of the exercise list screen: [all] keeps the whole catalog
 * (for the empty-state branching and the facet chip options) while
 * [filtered] is what the list renders.
 */
data class ExerciseListUiState(
    val all: List<Exercise> = emptyList(),
    val filtered: List<Exercise> = emptyList(),
    val muscleGroupOptions: List<String> = emptyList(),
    val equipmentOptions: List<String> = emptyList(),
    val filter: ExerciseListFilter = ExerciseListFilter(),
)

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
    val photoLoading: Boolean = false,
    val saving: Boolean = false,
    val saved: Boolean = false,
)

/**
 * ViewModel of the exercise catalog flow (list, form and photos). The same
 * class backs both destinations, each navigation entry getting its own
 * instance: the list uses [listState] (search/filter + [deactivate]/[delete]), the
 * form uses [formState] + the load/save/photo actions. All Room access
 * goes through [ExerciseRepository]; all photo IO through [ExerciseImageStore].
 *
 * Photo policy (spec): chosen/captured images are copied into internal
 * storage immediately (picker read grants are short-lived), the persisted
 * `photoUri` keeps only that local path, and replacing/removing a photo
 * deletes the previous *stored* file only after a successful save.
 */
class ExerciseViewModel(
    private val repository: ExerciseRepository,
    private val imageStore: ExerciseImageStore,
    private val cleanupScope: CoroutineScope,
    private val photoCopier: suspend (Uri) -> String = { uri ->
        withContext(Dispatchers.IO) { imageStore.copyToInternalStorage(uri) }
    },
    private val localizedName: (String) -> String = { it },
    private val application: Application? = null,
) : ViewModel() {

    private val _filter = MutableStateFlow(ExerciseListFilter())

    /**
     * Live state of the exercise list: the whole active catalog plus
     * the view narrowed by the current [ExerciseListFilter] and the
     * facet chip options derived from the catalog itself.
     */
    val listState: StateFlow<ExerciseListUiState> = combine(
        repository.observeActiveExercises(),
        repository.observeLastUsedAtByExerciseId(),
        _filter,
    ) { catalog, lastUsed, filter ->
        // Recently trained first (what you train today is on top),
        // never-used ones by name after.
        val ordered = orderCatalogByRecentUse(catalog, lastUsed)
        ExerciseListUiState(
            all = ordered,
            filtered = filterExercises(ordered, filter, localizedName),
            muscleGroupOptions = distinctFilterOptions(catalog.map { it.primaryMuscleGroup }),
            equipmentOptions = distinctFilterOptions(catalog.map { it.equipment }),
            filter = filter,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ExerciseListUiState())

    private val _formState = MutableStateFlow(ExerciseFormState())
    val formState: StateFlow<ExerciseFormState> = _formState.asStateFlow()

    /** Search query of the list (matches the exercise name, accent-insensitive). */
    fun updateQuery(query: String) = _filter.update { it.copy(query = query) }

    /** Facet action: null clears the muscle group filter (chip "Todos"). */
    fun selectMuscleGroup(muscleGroup: String?) = _filter.update { it.copy(muscleGroup = muscleGroup) }

    /** Facet action: null clears the equipment filter (chip "Todos"). */
    fun selectEquipment(equipment: String?) = _filter.update { it.copy(equipment = equipment) }

    /** Resets query and both facets. */
    fun clearFilter() {
        _filter.value = ExerciseListFilter()
    }

    private val _listError = MutableStateFlow<String?>(null)
    val listError: StateFlow<String?> = _listError.asStateFlow()

    private val _lastDeleteOutcome = MutableStateFlow<DeleteOutcome?>(null)
    val lastDeleteOutcome: StateFlow<DeleteOutcome?> = _lastDeleteOutcome.asStateFlow()

    /** Staging path of an in-flight camera capture, null when none. */
    private var captureStagingPath: String? = null
    private var photoJob: Job? = null
    private var photoSelection = 0L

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
                ExerciseFormState(
                    loaded = true,
                    saveError = application.localizedString(
                        R.string.exercise_error_not_found,
                        "Exercício não encontrado",
                    ),
                )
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
        // Saved-state guard: the screen pops back on `saved`, and a
        // second tap during that pop transition must not save twice.
        if (state.saving || state.saved) return
        if (state.photoLoading) {
            _formState.update {
                it.copy(
                    photoError = application.localizedString(
                        R.string.exercise_error_photo_wait,
                        "Aguarde o carregamento da foto",
                    ),
                )
            }
            return
        }
        val validation = validateExerciseInput(state.name)
        if (!validation.valid) {
            _formState.update {
                it.copy(nameError = application.localizedValidationMessage(validation.message))
            }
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
                _formState.update {
                    it.copy(
                        saving = false,
                        saveError = application.localizedValidationMessage(e.message)
                            ?: application.localizedString(
                                R.string.exercise_error_invalid,
                                "Exercício inválido",
                            ),
                    )
                }
            } catch (e: Exception) {
                _formState.update {
                    it.copy(
                        saving = false,
                        saveError = application.localizedString(
                            R.string.exercise_error_save,
                            "Erro ao salvar o exercício",
                        ),
                    )
                }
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
                _listError.value = application.localizedValidationMessage(e.message)
                    ?: application.localizedString(
                        R.string.exercise_error_not_found,
                        "Exercício não encontrado",
                    )
            } catch (e: Exception) {
                _listError.value = application.localizedString(
                    R.string.exercise_error_deactivate,
                    "Erro ao desativar o exercício",
                )
            }
        }
    }

    fun delete(exerciseId: Long) {
        viewModelScope.launch {
            try {
                _lastDeleteOutcome.value = repository.deleteCustomExercise(exerciseId)
            } catch (e: IllegalArgumentException) {
                _listError.value = application.localizedValidationMessage(e.message)
                    ?: application.localizedString(
                        R.string.exercise_error_not_found,
                        "Exercício não encontrado",
                    )
            } catch (e: Exception) {
                _listError.value = application.localizedString(
                    R.string.exercise_error_delete,
                    "Erro ao excluir o exercício",
                )
            }
        }
    }

    fun clearListError() {
        _listError.value = null
    }

    fun clearDeleteOutcome() {
        _lastDeleteOutcome.value = null
    }

    private fun attachPhoto(source: Uri, stagingPath: String?) {
        val selection = ++photoSelection
        photoJob?.cancel()
        _formState.update { it.copy(photoLoading = true, photoError = null) }
        photoJob = viewModelScope.launch {
            try {
                val newPath = photoCopier(source)
                if (selection != photoSelection) {
                    // A blocking provider finished after a newer choice (or
                    // after this form was abandoned): its result is unowned.
                    deleteFile(newPath)
                    return@launch
                }
                val pending = _formState.value.photoPath
                if (pending != null && pending != _formState.value.photoAtLoad && pending != newPath) {
                    deleteFile(pending)
                }
                _formState.update { it.copy(photoPath = newPath, photoError = null) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (selection == photoSelection) {
                    _formState.update {
                        it.copy(
                            photoError = application.localizedString(
                                R.string.exercise_error_photo_load,
                                "Não foi possível carregar a imagem",
                            ),
                        )
                    }
                }
            } finally {
                stagingPath?.let { deleteFile(it) }
                if (selection == photoSelection) {
                    _formState.update { it.copy(photoLoading = false) }
                }
            }
        }
    }

    override fun onCleared() {
        photoSelection++
        photoJob?.cancel()
        val state = _formState.value
        val pending = state.photoPath
        if (!state.saved && pending != null && pending != state.photoAtLoad) {
            cleanupScope.launch { imageStore.deleteIfExists(pending) }
        }
        super.onCleared()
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
                ExerciseViewModel(
                    container.exerciseRepository,
                    container.exerciseImageStore,
                    container.applicationScope,
                    localizedName = { name ->
                        com.gymfiik.app.ui.components.SEED_EXERCISE_NAME_RES[name]
                            ?.let { application.getString(it) } ?: name
                    },
                    application = application as Application,
                )
            }
        }
    }
}

/**
 * Orders the catalog so what the user trains most recently comes
 * first (most recent first); never-trained exercises keep their
 * alphabetical order at the end. Ties keep the original order.
 */
internal fun orderCatalogByRecentUse(
    catalog: List<Exercise>,
    lastUsedAtById: Map<Long, Long>,
): List<Exercise> = catalog.sortedWith(
    compareByDescending<Exercise> { lastUsedAtById[it.id] != null }
        .thenByDescending { lastUsedAtById[it.id] ?: 0L }
        .thenBy { it.name.lowercase() },
)
