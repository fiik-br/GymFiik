package com.gymfiik.app.ui.screens.templates

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.gymfiik.app.GymFiikApplication
import com.gymfiik.app.R
import com.gymfiik.app.domain.model.Exercise
import com.gymfiik.app.domain.model.MUSCLE_GROUPS
import com.gymfiik.app.domain.model.WorkoutTemplate
import com.gymfiik.app.domain.model.WorkoutTemplateExercise
import com.gymfiik.app.domain.model.hasWeekday
import com.gymfiik.app.domain.model.withWeekday
import com.gymfiik.app.domain.model.validateExerciseInput
import java.time.DayOfWeek
import com.gymfiik.app.domain.model.validateTemplateExerciseTargets
import com.gymfiik.app.domain.model.validateWorkoutTemplateInput
import com.gymfiik.app.repository.ExerciseRepository
import com.gymfiik.app.repository.WorkoutRepository
import com.gymfiik.app.ui.util.localizedString
import com.gymfiik.app.ui.util.localizedValidationMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * One exercise line while it is being edited in the ficha form.
 * [key] is a local, stable identity for Compose lists (the same
 * exercise may appear twice); [lineId] carries the persisted
 * `WorkoutTemplateExercise` id (`0` while the line is new) so an edit
 * of an existing ficha can update rows in place. Target fields stay
 * raw text while typing and are parsed/validated on save. [notes] is
 * carried through from the persisted line — the form has no per-line
 * notes editor (spec asks only for targets), but a save must not
 * silently drop stored notes either.
 */
data class TemplateExerciseDraft(
    val key: Long,
    val lineId: Long = 0,
    val exercise: Exercise,
    val targetSets: String = "",
    val targetRepsMin: String = "",
    val targetRepsMax: String = "",
    val restSeconds: String = "",
    val notes: String = "",
)

/** Editable target field of a draft line (each field updates in isolation). */
enum class TargetField { SETS, REPS_MIN, REPS_MAX, REST }

data class WorkoutTemplateFormState(
    val loaded: Boolean = false,
    val id: Long = 0,
    val name: String = "",
    val notes: String = "",
    /** Dias da semana em que a ficha se repete (bitmask; 0 = qualquer dia). */
    val weekdayMask: Int = 0,
    val lines: List<TemplateExerciseDraft> = emptyList(),
    val nameError: String? = null,
    val linesError: String? = null,
    val targetError: String? = null,
    val saveError: String? = null,
    val saving: Boolean = false,
    val saved: Boolean = false,
)

/**
 * Whether the form accepts another save tap: not while one is in
 * flight, and never again after a completed save. The screen pops
 * back on [WorkoutTemplateFormState.saved], and a second tap during
 * that pop transition must not save twice — on the create path it
 * would insert a duplicate ficha (same defect class fixed for the
 * exercise and body-metric forms in Task 10).
 */
internal fun canSubmitTemplateForm(state: WorkoutTemplateFormState): Boolean =
    !state.saving && !state.saved

/**
 * Picks the persistence primitive for a ficha-exercise edit (Task 4
 * review follow-up): when the incoming list has exactly the same
 * line ids in the same order as [persisted], only targets/notes can
 * have changed, so the changed lines are returned for a targeted
 * in-place update (`WorkoutRepository.updateTemplateExercise`) — no
 * delete+reinsert. Any added/removed/reordered line returns `null`,
 * meaning the atomic whole-list replace
 * (`WorkoutRepository.replaceTemplateExercises`) is the right
 * operation. An empty result means "nothing changed" and no writes
 * are needed.
 *
 * Incoming lines are expected normalized (orderIndex = position,
 * templateId = the ficha) so data-class equality isolates real
 * target/notes changes.
 */
internal fun targetedTemplateExerciseUpdates(
    persisted: List<WorkoutTemplateExercise>,
    incoming: List<WorkoutTemplateExercise>
): List<WorkoutTemplateExercise>? {
    if (persisted.size != incoming.size) return null
    persisted.forEachIndexed { index, persistedLine ->
        if (persistedLine.id != incoming[index].id) return null
    }
    return incoming.filterIndexed { index, line -> line != persisted[index] }
}

/**
 * ViewModel of the fichas (workout templates) flow. Mirrors the
 * exercise flow: the same class backs both destinations with one
 * instance per navigation entry — the list screen uses [templates]
 * + archive/reactivate, the form screen uses [formState] + the
 * load/draft/save actions. All Room access goes through
 * [WorkoutRepository] and [ExerciseRepository]; the UI only ever
 * sees domain models.
 *
 * Save strategy (Task 4 review follow-up): a new ficha is created
 * atomically with [WorkoutRepository.createTemplate]; an edit saves
 * name/notes through [WorkoutRepository.updateTemplate] (which
 * preserves `createdAt`/`active` — activation goes through the
 * archive/reactivate flows) and then persists the lines with the
 * narrowest primitive that fits: targeted in-place updates for pure
 * target/notes edits, the atomic whole-list replace otherwise (see
 * [targetedTemplateExerciseUpdates]). Past sessions are never
 * touched — they hold copies made when the workout started.
 */
class WorkoutTemplateViewModel(
    private val workoutRepository: WorkoutRepository,
    private val exerciseRepository: ExerciseRepository,
    private val application: Application? = null,
) : ViewModel() {

    /** Every ficha; the list screen shows active ones first and archived ones for reactivation. */
    val templates: StateFlow<List<WorkoutTemplate>> = workoutRepository.observeAllTemplates()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** When each ficha was last trained (templateId → session start). */
    val lastWorkoutByTemplate: StateFlow<Map<Long, Long>> =
        workoutRepository.observeLastWorkoutByTemplate()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /** Active catalog offered by the exercise picker of the form. */
    val exercises: StateFlow<List<Exercise>> = exerciseRepository.observeActiveExercises()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _formState = MutableStateFlow(WorkoutTemplateFormState())
    val formState: StateFlow<WorkoutTemplateFormState> = _formState.asStateFlow()

    private val _listError = MutableStateFlow<String?>(null)
    val listError: StateFlow<String?> = _listError.asStateFlow()

    private var nextDraftKey = 0L

    /**
     * Loads the form for [templateId]; `0` resets it for a new ficha.
     * Idempotent for the same id so recompositions (config changes)
     * never clobber what the user is typing.
     */
    fun load(templateId: Long) {
        val current = _formState.value
        if (current.loaded && current.id == templateId) return
        if (templateId == 0L) {
            _formState.value = WorkoutTemplateFormState(loaded = true)
            return
        }
        viewModelScope.launch {
            _formState.value = loadForm(templateId)
        }
    }

    private suspend fun loadForm(templateId: Long): WorkoutTemplateFormState {
        val template = workoutRepository.getTemplateById(templateId)
            ?: return WorkoutTemplateFormState(
                loaded = true,
                saveError = application.localizedString(
                    R.string.template_error_not_found,
                    "Ficha não encontrada",
                ),
            )
        val lines = workoutRepository.getTemplateExercises(templateId)
        val exercisesById = exerciseRepository
            .getExercisesByIds(lines.map { it.exerciseId })
            .associateBy { it.id }
        val drafts = lines.map { line ->
            TemplateExerciseDraft(
                key = nextDraftKey(),
                lineId = line.id,
                // The FK guarantees the exercise exists; the fallback is
                // pure defense for a hand-edited database.
                exercise = exercisesById[line.exerciseId]
                    ?: Exercise(
                        id = line.exerciseId,
                        name = application.localizedString(
                            R.string.session_exercise_fallback,
                            "Exercício %1\$d",
                            line.exerciseId,
                        ),
                    ),
                targetSets = line.targetSets?.toString().orEmpty(),
                targetRepsMin = line.targetRepsMin?.toString().orEmpty(),
                targetRepsMax = line.targetRepsMax?.toString().orEmpty(),
                restSeconds = line.restSeconds?.toString().orEmpty(),
                notes = line.notes.orEmpty(),
            )
        }
        return WorkoutTemplateFormState(
            loaded = true,
            id = template.id,
            name = template.name,
            notes = template.notes.orEmpty(),
            weekdayMask = template.weekdayMask,
            lines = drafts,
        )
    }

    fun updateName(value: String) = _formState.update { it.copy(name = value, nameError = null) }

    fun updateNotes(value: String) = _formState.update { it.copy(notes = value) }

    /** Marca/desmarca um dia da semana de repetição da ficha. */
    fun toggleWeekday(day: DayOfWeek) = _formState.update { state ->
        state.copy(
            weekdayMask = state.weekdayMask.withWeekday(
                day,
                included = !state.weekdayMask.hasWeekday(day),
            ),
        )
    }

    /** Appends the picked exercises to the end of the draft list (new lines go last). */
    fun addExercises(selected: List<Exercise>) {
        if (selected.isEmpty()) return
        _formState.update { state ->
            state.copy(
                lines = state.lines + selected.map { exercise ->
                    TemplateExerciseDraft(key = nextDraftKey(), exercise = exercise)
                },
                linesError = null,
            )
        }
    }

    /**
     * Cria um exercício personalizado direto do seletor da ficha, sem
     * inventar instruções nem buscar referências: nome e grupo (limitado
     * aos grupos aprovados) são validados, duplicatas são comparadas pela
     * chave [normalizedExerciseName] (caixa/acentos/espaços ignorados)
     * contra o catálogo inteiro, inclusive desativados, e o id persistido
     * volta em [onComplete] para entrar na seleção.
     * Falhas voltam como `Result.failure` com mensagem em português e não
     * alteram o formulário da ficha.
     */
    fun createCustomExercise(
        name: String,
        muscleGroup: String,
        onComplete: (Result<Long>) -> Unit,
    ) {
        viewModelScope.launch {
            val result = runCatching {
                require(muscleGroup in MUSCLE_GROUPS) {
                    application.localizedString(
                        R.string.exercise_choose_muscle_group,
                        "Escolha um grupo muscular",
                    )
                }
                require(validateExerciseInput(name, primaryMuscleGroup = muscleGroup).valid) {
                    application.localizedString(R.string.exercise_invalid_name, "Informe um nome válido")
                }
                val duplicate = exerciseRepository.getAllExercises().any {
                    normalizedExerciseName(it.name) == normalizedExerciseName(name)
                }
                require(!duplicate) {
                    application.localizedString(
                        R.string.exercise_already_in_catalog,
                        "Esse exercício já está no catálogo",
                    )
                }
                exerciseRepository.saveExercise(
                    Exercise(name = name.trim(), primaryMuscleGroup = muscleGroup),
                )
            }
            onComplete(result)
        }
    }

    fun removeLine(key: Long) = _formState.update { state ->
        state.copy(lines = state.lines.filterNot { it.key == key })
    }

    /** Moves a draft line one slot ([delta] = -1 up / +1 down); order stays stable. */
    fun moveLine(key: Long, delta: Int) = _formState.update { state ->
        val index = state.lines.indexOfFirst { it.key == key }
        if (index == -1) {
            state
        } else {
            val target = (index + delta).coerceIn(0, state.lines.size - 1)
            if (target == index) {
                state
            } else {
                val moved = state.lines.toMutableList().apply {
                    add(target, removeAt(index))
                }
                state.copy(lines = moved)
            }
        }
    }

    /** Updates a single target field of one draft line (no cross-field staleness while typing). */
    fun updateLineTarget(key: Long, field: TargetField, value: String) = _formState.update { state ->
        state.copy(
            lines = state.lines.map { line ->
                if (line.key != key) {
                    line
                } else {
                    when (field) {
                        TargetField.SETS -> line.copy(targetSets = value)
                        TargetField.REPS_MIN -> line.copy(targetRepsMin = value)
                        TargetField.REPS_MAX -> line.copy(targetRepsMax = value)
                        TargetField.REST -> line.copy(restSeconds = value)
                    }
                }
            },
            targetError = null,
        )
    }

    /**
     * Validates the ficha (spec: "nome obrigatório", "pelo menos um
     * exercício") and every line's targets, then persists through
     * the repository. On success signals
     * [WorkoutTemplateFormState.saved] so the screen can navigate
     * back; on failure records a message and keeps everything the
     * user typed. Further taps are rejected while a save is in
     * flight and after it completed (see [canSubmitTemplateForm]),
     * so the pop transition can never insert a duplicate ficha.
     */
    fun save() {
        val state = _formState.value
        if (!state.loaded || !canSubmitTemplateForm(state)) return
        val nameValidation = validateWorkoutTemplateInput(state.name)
        if (!nameValidation.valid) {
            _formState.update {
                it.copy(nameError = application.localizedValidationMessage(nameValidation.message))
            }
            return
        }
        if (state.lines.isEmpty()) {
            _formState.update {
                it.copy(
                    linesError = application.localizedString(
                        R.string.template_error_need_exercise,
                        "Adicione pelo menos um exercício à ficha",
                    ),
                )
            }
            return
        }
        val unparseable = state.lines.firstOrNull(::hasUnparseableTarget)
        if (unparseable != null) {
            _formState.update {
                it.copy(
                    targetError = application.localizedString(
                        R.string.template_error_target_numbers,
                        "Alvos de \"%1\$s\": use apenas números",
                        unparseable.exercise.name,
                    ),
                )
            }
            return
        }
        val lines = state.lines.mapIndexed { index, draft ->
            WorkoutTemplateExercise(
                id = draft.lineId,
                templateId = state.id,
                exerciseId = draft.exercise.id,
                orderIndex = index,
                targetSets = draft.targetSets.trim().toIntOrNull(),
                targetRepsMin = draft.targetRepsMin.trim().toIntOrNull(),
                targetRepsMax = draft.targetRepsMax.trim().toIntOrNull(),
                restSeconds = draft.restSeconds.trim().toIntOrNull(),
                notes = draft.notes.trim().ifBlank { null },
            )
        }
        for ((line, draft) in lines.zip(state.lines)) {
            val validation = validateTemplateExerciseTargets(
                line.targetSets,
                line.targetRepsMin,
                line.targetRepsMax,
                line.restSeconds
            )
            if (!validation.valid) {
                _formState.update {
                    it.copy(
                        targetError = application.localizedString(
                            R.string.template_error_target_line,
                            "\"%1\$s\": %2\$s",
                            draft.exercise.name,
                            application.localizedValidationMessage(validation.message).orEmpty(),
                        ),
                    )
                }
                return
            }
        }

        val name = state.name.trim()
        val notes = state.notes.trim().ifBlank { null }
        val weekdayMask = state.weekdayMask
        _formState.update {
            it.copy(
                saving = true,
                nameError = null,
                linesError = null,
                targetError = null,
                saveError = null,
            )
        }
        viewModelScope.launch {
            try {
                if (state.id == 0L) {
                    workoutRepository.createTemplate(
                        WorkoutTemplate(name = name, notes = notes, weekdayMask = weekdayMask),
                        lines
                    )
                } else {
                    saveEdit(
                        id = state.id,
                        name = name,
                        notes = notes,
                        weekdayMask = weekdayMask,
                        lines = lines,
                    )
                }
                _formState.update { it.copy(saving = false, saved = true) }
            } catch (e: IllegalArgumentException) {
                _formState.update {
                    it.copy(
                        saving = false,
                        saveError = application.localizedValidationMessage(e.message)
                            ?: application.localizedString(R.string.template_invalid, "Ficha inválida"),
                    )
                }
            } catch (e: Exception) {
                _formState.update {
                    it.copy(
                        saving = false,
                        saveError = application.localizedString(
                            R.string.template_error_save,
                            "Erro ao salvar a ficha",
                        ),
                    )
                }
            }
        }
    }

    /**
     * Edit save: name/notes go through [WorkoutRepository.updateTemplate]
     * (preserves `createdAt`/`active`), then the lines take the
     * narrowest primitive — targeted in-place updates for pure
     * target/notes edits, the atomic whole-list replace for
     * add/remove/reorder (see [targetedTemplateExerciseUpdates]).
     */
    private suspend fun saveEdit(
        id: Long,
        name: String,
        notes: String?,
        weekdayMask: Int,
        lines: List<WorkoutTemplateExercise>
    ) {
        workoutRepository.updateTemplate(
            WorkoutTemplate(id = id, name = name, notes = notes, weekdayMask = weekdayMask),
        )
        val persisted = workoutRepository.getTemplateExercises(id)
        val targeted = targetedTemplateExerciseUpdates(persisted, lines)
        if (targeted == null) {
            workoutRepository.replaceTemplateExercises(id, lines)
        } else {
            targeted.forEach { workoutRepository.updateTemplateExercise(id, it) }
        }
    }

    private fun hasUnparseableTarget(draft: TemplateExerciseDraft): Boolean =
        listOf(draft.targetSets, draft.targetRepsMin, draft.targetRepsMax, draft.restSeconds)
            .any { it.isNotBlank() && it.trim().toIntOrNull() == null }

    /**
     * Archive flow (soft delete): hides the ficha while every session
     * recorded from it stays intact. Failures surface via [listError].
     */
    fun archive(templateId: Long) = launchListAction {
        workoutRepository.archiveTemplate(templateId)
    }

    /** Reactivation flow: makes an archived ficha active again. */
    fun reactivate(templateId: Long) = launchListAction {
        workoutRepository.reactivateTemplate(templateId)
    }

    fun delete(templateId: Long) = launchListAction {
        workoutRepository.deleteTemplate(templateId)
    }

    fun reorderTemplates(ids: List<Long>) = launchListAction {
        workoutRepository.reorderTemplates(ids)
    }

    private fun launchListAction(action: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                action()
            } catch (e: IllegalArgumentException) {
                _listError.value = application.localizedValidationMessage(e.message)
                    ?: application.localizedString(R.string.template_error_not_found, "Ficha não encontrada")
            } catch (e: Exception) {
                _listError.value = application.localizedString(
                    R.string.template_error_update,
                    "Erro ao atualizar a ficha",
                )
            }
        }
    }

    fun clearListError() {
        _listError.value = null
    }

    private fun nextDraftKey(): Long {
        nextDraftKey += 1
        return nextDraftKey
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
                WorkoutTemplateViewModel(
                    container.workoutRepository,
                    container.exerciseRepository,
                    application as Application,
                )
            }
        }
    }
}
