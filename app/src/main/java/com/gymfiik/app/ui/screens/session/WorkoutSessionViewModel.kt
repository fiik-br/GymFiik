package com.gymfiik.app.ui.screens.session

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
import com.gymfiik.app.domain.model.ExerciseLastSet
import com.gymfiik.app.domain.model.MUSCLE_GROUPS
import com.gymfiik.app.domain.model.WorkoutSet
import com.gymfiik.app.domain.model.WorkoutSetType
import com.gymfiik.app.domain.model.WorkoutTemplate
import com.gymfiik.app.domain.model.missedWorkoutDate
import com.gymfiik.app.domain.model.validateExerciseInput
import com.gymfiik.app.domain.model.validateWorkoutSetNumbers
import com.gymfiik.app.repository.ExerciseRepository
import com.gymfiik.app.repository.SettingsRepository
import com.gymfiik.app.repository.WorkoutRepository
import com.gymfiik.app.ui.components.formatDecimalValue
import com.gymfiik.app.ui.util.localizedString
import java.time.DayOfWeek
import java.time.LocalDate
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Editable field of the set form of one exercise (each field updates in isolation). */
enum class SetField { REPS, WEIGHT, RPE, NOTES }

/**
 * Pre-fills a set form with how the exercise went the last time it was
 * trained, so the common case ("repeat last time") is one tap. A null
 * [previous] (never trained) leaves the form empty. Values stay raw
 * text: the user can overwrite anything before registering.
 */
internal fun seedDraftFrom(previous: ExerciseLastSet?): SetDraft =
    if (previous == null) {
        SetDraft()
    } else {
        SetDraft(
            reps = previous.reps.toString(),
            weightKg = formatDecimalValue(previous.weightKg),
            rpe = previous.rpe?.let { formatDecimalValue(it) } ?: "",
        )
    }

/**
 * Raw set-form text of one session exercise. Values stay raw text
 * while typing and are only parsed/validated on "Registrar série",
 * so a validation error never blocks typing (spec: "campos numéricos
 * inválidos" surface after the tap, not on every keystroke).
 */
data class SetDraft(
    val reps: String = "",
    val weightKg: String = "",
    val rpe: String = "",
    val notes: String = "",
    val setType: WorkoutSetType = WorkoutSetType.PRINCIPAL,
)

/**
 * The set just logged, kept around for a few seconds so the snackbar
 * can offer "Desfazer": the row is deleted and the draft the user had
 * typed is restored, making an accidental set a one-tap fix.
 */
data class UndoCandidate(
    val setId: Long,
    val sessionExerciseId: Long,
    val draftBeforeLog: SetDraft,
)

/** Result of parsing a [SetDraft] into repository-ready values. */
internal sealed interface SetDraftParse {
    data class Valid(
        val reps: Int,
        val weightKg: Double,
        val rpe: Double?,
        val notes: String?,
        val setType: WorkoutSetType = WorkoutSetType.PRINCIPAL,
    ) : SetDraftParse

    data class Invalid(val message: String) : SetDraftParse
}

/**
 * Parses/validates a set draft against the spec rules before the
 * repository re-checks them (`WorkoutRepository.logSet`). Decimals
 * accept the pt-BR comma ("82,5") as well as the dot; reps must be a
 * positive whole number, weight is required but may be `0` (peso
 * corporal) and RPE is optional within `1..10`.
 */
internal fun parseSetDraft(draft: SetDraft): SetDraftParse {
    val reps = draft.reps.trim().toIntOrNull()
        ?: return SetDraftParse.Invalid("Informe as repetições (número maior que zero)")
    if (reps <= 0) return SetDraftParse.Invalid("Repetições devem ser maiores que zero")

    val weight = parseLooseDecimal(draft.weightKg)
        ?: return SetDraftParse.Invalid("Informe a carga em kg (use 0 para peso corporal)")

    val rpeText = draft.rpe.trim()
    val rpe = if (rpeText.isEmpty()) null else parseLooseDecimal(rpeText)
    if (rpeText.isNotEmpty() && rpe == null) {
        return SetDraftParse.Invalid("RPE deve estar entre 1 e 10")
    }
    val numbers = validateWorkoutSetNumbers(weight, rpe)
    if (!numbers.valid) {
        return SetDraftParse.Invalid(numbers.message ?: "Valores da série inválidos")
    }

    return SetDraftParse.Valid(
        reps = reps,
        weightKg = weight,
        rpe = rpe,
        notes = draft.notes.trim().ifBlank { null },
        setType = draft.setType,
    )
}

/** Parses pt-BR friendly decimals: `12,5` and `12.5` are both accepted. */
private fun parseLooseDecimal(text: String): Double? =
    text.trim().replace(',', '.').toDoubleOrNull()

/**
 * Draft policy after a set is logged: the numbers stay (consecutive
 * sets usually repeat them, so the next tap is one edit away) while
 * the per-set note is cleared (a note belongs to the set it was
 * logged with, and silently duplicating it would pollute history).
 */
internal fun draftAfterLoggedSet(draft: SetDraft): SetDraft = draft.copy(notes = "")

/**
 * Number of sets logged so far in a session. The finish dialog uses it
 * to treat the spec's "tentativa de finalizar treino sem dados
 * relevantes" (*Erros e estados vazios*): a zero count renders an
 * explicit warning instead of the regular reassurance — history is
 * append-only, so an accidentally-finished empty session is permanent.
 */
internal fun loggedSetCount(exercises: List<OngoingExercise>): Int =
    exercises.sumOf { it.sets.size }

internal fun removeSetAndResequence(sets: List<WorkoutSet>, setId: Long): List<WorkoutSet> =
    sets.filterNot { it.id == setId }.mapIndexed { index, set -> set.copy(setNumber = index + 1) }

internal fun lastWeightForPrefill(sets: List<WorkoutSet>): Double =
    sets.maxWithOrNull(compareBy<WorkoutSet> { it.setNumber }.thenBy { it.id })?.weightKg ?: 0.0

/** One exercise of the ongoing session with the sets logged so far. */
data class OngoingExercise(
    val sessionExerciseId: Long,
    val exercise: Exercise,
    val sets: List<WorkoutSet>,
)

/** The session being executed, with its exercises in copy order. */
data class OngoingSession(
    val sessionId: Long,
    val templateId: Long? = null,
    val templateName: String,
    val startedAt: Long,
    val exercises: List<OngoingExercise>,
)

/** True when the session's exercise list no longer mirrors the ficha it started from. */
internal fun sessionExercisesChanged(baseline: List<Long>, current: List<Long>): Boolean =
    baseline != current

/** Chave de duplicata do picker: minúsculas, sem acentos/espaços extras. */
private fun normalizedSessionExerciseName(value: String): String =
    com.gymfiik.app.ui.screens.templates.normalizedExerciseName(value)

/**
 * UI state of the workout session screen. `ongoing == null` means the
 * ficha chooser is shown; [drafts]/[formErrors] are keyed by the
 * session-exercise id so each exercise card edits and reports errors
 * in isolation (rapid keystrokes in different cards never overwrite
 * each other with stale sibling values).
 */
data class WorkoutSessionUiState(
    val loaded: Boolean = false,
    val starting: Boolean = false,
    val logging: Boolean = false,
    val finishing: Boolean = false,
    val finished: Boolean = false,
    val ongoing: OngoingSession? = null,
    val drafts: Map<Long, SetDraft> = emptyMap(),
    val formErrors: Map<Long, String> = emptyMap(),
    /** Rest countdown pinned at the bottom; null when no rest is running. */
    val restRemainingSeconds: Int? = null,
    val restTotalSeconds: Int = 0,
    /** Rest target (seconds) per session exercise, from the ficha line. */
    val restTargets: Map<Long, Int> = emptyMap(),
    /** The user added/removed exercises mid-workout vs. the original ficha. */
    val exercisesChangedFromTemplate: Boolean = false,
    /** Resumo comemorativo apresentado logo após finalizar (null = nada a mostrar). */
    val finishedSummary: com.gymfiik.app.domain.model.WorkoutSummary? = null,
    /** Reação atual do pet da sessão (balão de fala + animação). */
    val petReaction: PetReaction? = null,
    /**
     * Data (epochDay) do treino perdido que esta sessão representa
     * quando o usuário inicia a ficha de um dia anterior; null quando o
     * treino é de hoje. Habilita a pergunta pós-treino.
     */
    val missedDayEpochDay: Long? = null,
    /** Pergunta de dia pendente, exibida depois do resumo comemorativo. */
    val awaitingDayChoice: Boolean = false,
)

/**
 * ViewModel of the workout session flow: choose a ficha → start the
 * session → log sets → finish. All Room access goes through
 * [WorkoutRepository] (session start copies the ficha, so history is
 * stable against later ficha edits) and [ExerciseRepository] (names
 * resolve even for deactivated exercises); the UI only sees domain
 * models.
 *
 * One-workout rule: on entry the ViewModel resumes the most recent
 * unfinished session instead of offering to start another one, so a
 * single back stack can never pile up concurrent "ongoing" sessions.
 * Starting from a ficha shortcut while a workout is already running
 * resumes the running one and says so (never fails silently).
 */
class WorkoutSessionViewModel(
    private val workoutRepository: WorkoutRepository,
    private val exerciseRepository: ExerciseRepository,
    private val dailyRepository: com.gymfiik.app.repository.DailyRepository? = null,
    private val settingsRepository: SettingsRepository? = null,
    private val application: Application? = null,
) : ViewModel() {

    /** Posição salva do pet (normalizada 0..1) dentro da área da sessão. */
    val petOffset: StateFlow<Pair<Float, Float>> =
        (settingsRepository?.petOffset ?: flowOf(1f to 1f))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 1f to 1f)

    fun setPetOffset(normalizedX: Float, normalizedY: Float) {
        viewModelScope.launch {
            settingsRepository?.setPetOffset(normalizedX, normalizedY)
        }
    }

    fun resetPetOffset() {
        viewModelScope.launch { settingsRepository?.resetPetOffset() }
        publishPetReaction(PetReactionKind.RESET)
    }

    /** Active fichas offered by the chooser (archived ones must be reactivated first). */
    val templates: StateFlow<List<WorkoutTemplate>> = workoutRepository.observeActiveTemplates()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Active catalog offered when adding an exercise mid-workout. */
    val catalog: StateFlow<List<Exercise>> = exerciseRepository.observeActiveExercises()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Exercise ids (in order) the running session started with. */
    private var baselineExerciseIds: List<Long> = emptyList()

    private val _state = MutableStateFlow(WorkoutSessionUiState())
    val state: StateFlow<WorkoutSessionUiState> = _state.asStateFlow()

    /** Transient errors/notices for the snackbar (chooser, finish, load). */
    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    /** Set just logged, exposed for the "Desfazer" snackbar action. */
    private val _undoCandidate = MutableStateFlow<UndoCandidate?>(null)
    val undoCandidate: StateFlow<UndoCandidate?> = _undoCandidate.asStateFlow()

    /** Running rest countdown (re-created per logged set). */
    private var restJob: Job? = null

    /** Whether the current rest already published its "done" notice. */
    private var restDoneNotified = false

    /** Id crescente das reações do pet para a UI reiniciar animação/balão. */
    private var petReactionSequence = 0L
    private var petTapVariant = 0

    private fun publishPetReaction(kind: PetReactionKind, variant: Int = 0) {
        petReactionSequence += 1
        val reaction = PetReaction(id = petReactionSequence, kind = kind, variant = variant)
        _state.update { it.copy(petReaction = reaction) }
    }

    /**
     * Starts (or restarts) the rest countdown after a set, using the
     * rest target of that exercise's line in the ficha. No target
     * means no timer — the app never invents a rest the ficha didn't
     * ask for. Reaching zero keeps the bar visible ("descanso
     * concluído") until the next set or [skipRest].
     */
    private fun startRest(totalSeconds: Int?) {
        restJob?.cancel()
        restDoneNotified = false
        if (totalSeconds == null || totalSeconds <= 0) {
            _state.update { it.copy(restRemainingSeconds = null, restTotalSeconds = 0) }
            return
        }
        restJob = viewModelScope.launch {
            _state.update {
                it.copy(restRemainingSeconds = totalSeconds, restTotalSeconds = totalSeconds)
            }
            var remaining = totalSeconds
            var halfNotified = false
            while (remaining > 0) {
                delay(1_000)
                remaining -= 1
                _state.update { it.copy(restRemainingSeconds = remaining) }
                if (!halfNotified && totalSeconds >= 10 && remaining == totalSeconds / 2) {
                    halfNotified = true
                    publishPetReaction(PetReactionKind.REST_HALF)
                }
            }
        }
    }

    /** "Pular": the user doesn't want the rest — drop the timer. */
    fun skipRest() {
        restJob?.cancel()
        restDoneNotified = false
        _state.update { it.copy(restRemainingSeconds = null, restTotalSeconds = 0) }
    }

    /** Guards the entry check so recompositions never re-run it. */
    private var startJob: Job? = null

    /**
     * Entry point of the screen. Resumes the ongoing session when one
     * exists; otherwise [templateId] != 0 auto-starts that ficha (the
     * ficha-list "Iniciar treino" shortcut) or the chooser is shown.
     * Idempotent (Job-guarded), so config changes never clobber what
     * the user is doing.
     */
    fun start(templateId: Long = 0L, selectedDayOrdinal: Int? = null) {
        if (startJob != null) return
        startJob = viewModelScope.launch {
            val ongoing = try {
                workoutRepository.getOngoingSession()
            } catch (e: Exception) {
                _message.value = application.localizedString(R.string.session_error_load, "Erro ao carregar o treino")
                null
            }
            when {
                ongoing != null -> {
                    loadOngoing(ongoing.id, missedDayEpochDay = ongoing.missedDayEpochDay)
                    if (templateId != 0L) {
                        _message.value = application.localizedString(
                            R.string.session_already_running,
                            "Você já tem um treino em andamento",
                        )
                    }
                }
                templateId != 0L -> {
                    _state.update { it.copy(starting = true) }
                    startTemplateSession(templateId, selectedDayOrdinal)
                }
                else -> _state.update { it.copy(loaded = true) }
            }
        }
    }

    /** Chooser action: starts a session from [templateId]. */
    fun startFromTemplate(templateId: Long) {
        val state = _state.value
        if (!state.loaded || state.starting || state.ongoing != null) return
        _state.update { it.copy(starting = true) }
        viewModelScope.launch { startTemplateSession(templateId) }
    }

    private suspend fun startTemplateSession(
        templateId: Long,
        selectedDayOrdinal: Int? = null,
    ) {
        try {
            val selectedDay = selectedDayOrdinal
                ?.takeIf { it in 1..7 }
                ?.let { DayOfWeek.of(it) }
            val template = workoutRepository.getTemplateById(templateId)
            val missedDay = template?.let {
                missedWorkoutDate(LocalDate.now(), selectedDay, it.weekdayMask)
            }
            val missedDayEpochDay = missedDay?.toEpochDay()
            val sessionId = workoutRepository.startSession(
                templateId,
                missedDayEpochDay = missedDayEpochDay,
            )
            loadOngoing(sessionId, missedDayEpochDay = missedDayEpochDay)
        } catch (e: IllegalArgumentException) {
            // e.g. ficha archived/emptied between the list and the tap.
            _state.update { it.copy(starting = false, loaded = true) }
            _message.value = e.message ?: application.localizedString(R.string.template_invalid, "Ficha inválida")
        } catch (e: Exception) {
            _state.update { it.copy(starting = false, loaded = true) }
            _message.value = application.localizedString(R.string.session_error_start, "Erro ao iniciar o treino")
        }
    }

    /** Updates a single set-form field of one exercise (no cross-field staleness while typing). */
    fun updateDraft(sessionExerciseId: Long, field: SetField, value: String) = _state.update { state ->
        val draft = state.drafts[sessionExerciseId] ?: SetDraft()
        val updated = when (field) {
            SetField.REPS -> draft.copy(reps = value)
            SetField.WEIGHT -> draft.copy(weightKg = value)
            SetField.RPE -> draft.copy(rpe = value)
            SetField.NOTES -> draft.copy(notes = value)
        }
        state.copy(
            drafts = state.drafts + (sessionExerciseId to updated),
            formErrors = state.formErrors - sessionExerciseId,
        )
    }

    /** Escolhe o tipo da próxima série a registrar (aquecimento, principal, back-off, falha). */
    fun setSetType(sessionExerciseId: Long, setType: WorkoutSetType) = _state.update { state ->
        val draft = state.drafts[sessionExerciseId] ?: SetDraft()
        state.copy(
            drafts = state.drafts + (sessionExerciseId to draft.copy(setType = setType)),
        )
    }

    /**
     * Validates the draft and logs a set for one session exercise.
     * Validation errors are shown inline in that exercise's card and
     * keep everything typed; the persisted set returned by the
     * repository is appended to that exercise only, leaving other
     * cards and drafts untouched. On success the numbers stay
     * pre-filled for the next set and the note is cleared (see
     * [draftAfterLoggedSet]).
     */
    /** Repetir série: preenche o rascunho com a última série registrada deste exercício. */
    fun repeatLastSet(sessionExerciseId: Long) {
        val ongoing = _state.value.ongoing ?: return
        val last = ongoing.exercises.firstOrNull { it.sessionExerciseId == sessionExerciseId }
            ?.sets?.maxByOrNull { it.setNumber } ?: return
        _state.update { current ->
            current.copy(
                drafts = current.drafts + (
                    sessionExerciseId to SetDraft(
                        reps = last.reps.toString(),
                        weightKg = formatDecimalValue(last.weightKg),
                        rpe = last.rpe?.let { formatDecimalValue(it) } ?: "",
                        notes = last.notes ?: "",
                        setType = last.setType,
                    )
                ),
            )
        }
    }

    fun logSet(sessionExerciseId: Long) {
        val state = _state.value
        val ongoing = state.ongoing ?: return
        if (state.logging) return
        if (ongoing.exercises.none { it.sessionExerciseId == sessionExerciseId }) return
        val draftBefore = state.drafts[sessionExerciseId] ?: SetDraft()
        val parsed = parseSetDraft(draftBefore)
        when (parsed) {
            is SetDraftParse.Invalid -> {
                _state.update {
                    it.copy(formErrors = it.formErrors + (sessionExerciseId to parsed.message))
                }
                return
            }
            is SetDraftParse.Valid -> {
                _state.update {
                    it.copy(logging = true, formErrors = it.formErrors - sessionExerciseId)
                }
                viewModelScope.launch {
                    try {
                        val set = workoutRepository.logSet(
                            sessionExerciseId = sessionExerciseId,
                            reps = parsed.reps,
                            weightKg = parsed.weightKg,
                            rpe = parsed.rpe,
                            notes = parsed.notes,
                            setType = parsed.setType,
                        )
                        _state.update { current ->
                            current.copy(
                                logging = false,
                                ongoing = current.ongoing?.let { o ->
                                    o.copy(
                                        exercises = o.exercises.map { e ->
                                            if (e.sessionExerciseId == sessionExerciseId) {
                                                e.copy(sets = e.sets + set)
                                            } else {
                                                e
                                            }
                                        }
                                    )
                                },
                                drafts = current.drafts + (
                                    sessionExerciseId to draftAfterLoggedSet(
                                        current.drafts[sessionExerciseId] ?: SetDraft()
                                    )
                                    ),
                                formErrors = current.formErrors - sessionExerciseId,
                            )
                        }
                        // Haptic + "Desfazer" for a few seconds.
                        _undoCandidate.value = UndoCandidate(
                            setId = set.id,
                            sessionExerciseId = sessionExerciseId,
                            draftBeforeLog = draftBefore,
                        )
                        // O companheiro reage à série: tipo, primeira série, marcos e falas variadas.
                        val completedSets = _state.value.ongoing?.exercises?.sumOf { it.sets.size } ?: 1
                        val reactionKind = petReactionKindForSet(parsed.setType, completedSets)
                        publishPetReaction(
                            kind = reactionKind,
                            variant = petReactionVariantForSet(reactionKind, completedSets),
                        )
                        // Rest countdown uses the ficha's target for this line.
                        startRest(state.restTargets[sessionExerciseId])
                    } catch (e: IllegalArgumentException) {
                        _state.update {
                            it.copy(
                                logging = false,
                                formErrors = it.formErrors + (
                                    sessionExerciseId to (e.message ?: application.localizedString(
                                        R.string.session_invalid_set,
                                        "Série inválida",
                                    ))
                                ),
                            )
                        }
                    } catch (e: Exception) {
                        _state.update {
                            it.copy(
                                logging = false,
                                formErrors = it.formErrors + (
                                    sessionExerciseId to application.localizedString(
                                        R.string.session_error_log_set,
                                        "Erro ao registrar a série",
                                    )
                                ),
                            )
                        }
                    }
                }
            }
        }
    }

    /**
     * Finishes the session (optional notes replace the session notes).
     * On success signals [WorkoutSessionUiState.finished] so the screen
     * navigates to the history; on failure the message surfaces via
     * [message] and the workout stays exactly as it was.
     */
    /**
     * Adds exercises picked mid-workout to the running session.
     * Failures surface via [message]; the session stays untouched.
     */
    fun addExercises(selected: List<Exercise>) {
        val ongoing = _state.value.ongoing ?: return
        if (selected.isEmpty() || _state.value.logging) return
        viewModelScope.launch {
            try {
                var current = ongoing
                for (exercise in selected) {
                    val line = workoutRepository.addExerciseToSession(current.sessionId, exercise.id)
                    val previous = runCatching {
                        workoutRepository.getLastSetForExercise(exercise.id, current.sessionId)
                    }.getOrNull()
                    val added = OngoingExercise(
                        sessionExerciseId = line.id,
                        exercise = exercise,
                        sets = emptyList(),
                    )
                    current = current.copy(exercises = current.exercises + added)
                    _state.update { state ->
                        state.copy(
                            ongoing = current,
                            drafts = state.drafts + (added.sessionExerciseId to seedDraftFrom(previous)),
                            exercisesChangedFromTemplate = sessionExercisesChanged(
                                baselineExerciseIds,
                                current.exercises.map { it.exercise.id },
                            ),
                        )
                    }
                }
            } catch (e: Exception) {
                _message.value = e.message ?: application.localizedString(
                    R.string.session_error_add_exercise,
                    "Não foi possível adicionar o exercício",
                )
            }
        }
    }

    /**
     * Creates a custom exercise straight from the mid-workout picker,
     * mirroring the ficha form: name/group validated, duplicates by
     * normalized name rejected. The new id returns via [onComplete];
     * the picker then offers it for confirmation like any catalog row.
     */
    fun createCustomExercise(
        name: String,
        muscleGroup: String,
        onComplete: (Result<Long>) -> Unit,
    ) {
        viewModelScope.launch {
            val result = runCatching {
                require(muscleGroup in MUSCLE_GROUPS) {
                    application.localizedString(R.string.exercise_choose_muscle_group, "Escolha um grupo muscular")
                }
                require(validateExerciseInput(name, primaryMuscleGroup = muscleGroup).valid) {
                    application.localizedString(R.string.exercise_invalid_name, "Informe um nome válido")
                }
                val duplicate = exerciseRepository.getAllExercises().any {
                    normalizedSessionExerciseName(it.name) == normalizedSessionExerciseName(name)
                }
                require(!duplicate) {
                    application.localizedString(R.string.exercise_already_in_catalog, "Esse exercício já está no catálogo")
                }
                exerciseRepository.saveExercise(
                    Exercise(name = name.trim(), primaryMuscleGroup = muscleGroup),
                )
            }
            onComplete(result)
        }
    }

    /** Removes one exercise (and its sets) from the running session. */
    fun removeExercise(sessionExerciseId: Long) {
        val ongoing = _state.value.ongoing ?: return
        if (_state.value.logging) return
        if (ongoing.exercises.none { it.sessionExerciseId == sessionExerciseId }) return
        viewModelScope.launch {
            try {
                workoutRepository.removeExerciseFromSession(sessionExerciseId)
                if (_undoCandidate.value?.sessionExerciseId == sessionExerciseId) {
                    _undoCandidate.value = null
                }
                _state.update { state ->
                    val remaining = state.ongoing?.exercises
                        ?.filterNot { it.sessionExerciseId == sessionExerciseId }
                        ?: emptyList()
                    state.copy(
                        ongoing = state.ongoing?.copy(exercises = remaining),
                        drafts = state.drafts - sessionExerciseId,
                        formErrors = state.formErrors - sessionExerciseId,
                        restTargets = state.restTargets - sessionExerciseId,
                        exercisesChangedFromTemplate = sessionExercisesChanged(
                            baselineExerciseIds,
                            remaining.map { it.exercise.id },
                        ),
                    )
                }
            } catch (e: Exception) {
                _message.value = e.message ?: application.localizedString(
                    R.string.session_error_remove_exercise,
                    "Não foi possível remover o exercício",
                )
            }
        }
    }

    fun finish(notes: String?, applySessionToTemplate: Boolean = false) {
        val ongoing = _state.value.ongoing ?: return
        if (_state.value.finishing) return
        restJob?.cancel()
        restDoneNotified = false
        _state.update { it.copy(finishing = true, restRemainingSeconds = null, restTotalSeconds = 0) }
        viewModelScope.launch {
            try {
                // Antes de gravar o fim: captura o total de XP anterior e os
                // recordes — depois de concluir, o próprio treino já contaria.
                val before = runCatching { workoutRepository.observeRankingPoints().first() }
                    .getOrDefault(0L)
                val previousBests = ongoing.exercises.associate { line ->
                    val best = runCatching {
                        workoutRepository.getBestWeightForExercise(line.exercise.id, ongoing.sessionId)
                    }.getOrNull() ?: 0.0
                    line.exercise.id to best
                }
                val weekCount = runCatching {
                    dailyRepository?.sessionsThisWeek() ?: 0
                }.getOrDefault(0)
                val weeklyGoal = runCatching {
                    dailyRepository?.observeWeeklyGoal()?.first() ?: 3
                }.getOrDefault(3)
                val includeWarmups = runCatching {
                    settingsRepository?.warmupSetsCountForRanking?.first() ?: false
                }.getOrDefault(false)

                workoutRepository.finishSession(
                    ongoing.sessionId,
                    notes?.trim()?.ifBlank { null },
                    applySessionToTemplate = applySessionToTemplate && ongoing.templateId != null,
                )
                val summary = com.gymfiik.app.domain.model.buildWorkoutSummary(
                    startedAt = ongoing.startedAt,
                    finishedAt = System.currentTimeMillis(),
                    exercises = ongoing.exercises.map { it.exercise.name to it.sets },
                    previousTotalPoints = before,
                    previousBestByExercise = previousBests,
                    exerciseIds = ongoing.exercises.associate { it.exercise.name to it.exercise.id },
                    weeklySessionsBefore = weekCount,
                    weeklyGoal = weeklyGoal,
                    includeWarmups = includeWarmups,
                )
                _state.update { it.copy(finishing = false, finishedSummary = summary) }
                // O companheiro comemora o treino concluído.
                publishPetReaction(PetReactionKind.FINISH)
            } catch (e: IllegalArgumentException) {
                _state.update { it.copy(finishing = false) }
                _message.value = e.message ?: application.localizedString(R.string.session_not_found, "Sessão não encontrada")
            } catch (e: Exception) {
                _state.update { it.copy(finishing = false) }
                _message.value = application.localizedString(R.string.session_error_finish, "Erro ao finalizar o treino")
            }
        }
    }

    /**
     * Dismisses the celebration card and leaves to the history — or,
     * quando o treino foi iniciado para um dia anterior, abre a
     * pergunta de qual dia deve contar antes de sair.
     */
    fun consumeFinishedSummary() {
        val current = _state.value
        if (current.missedDayEpochDay != null) {
            _state.update {
                it.copy(
                    finishedSummary = null,
                    awaitingDayChoice = true,
                    petReaction = null,
                )
            }
        } else {
            _state.update {
                it.copy(
                    finishedSummary = null,
                    finished = true,
                    petReaction = null,
                )
            }
        }
    }

    /**
     * Aplica a escolha pós-treino: `true` move a sessão concluída para
     * o dia perdido; `false` mantém hoje. Só então libera a saída para
     * o histórico.
     */
    fun resolveMissedDay(useMissedDay: Boolean) {
        val current = _state.value
        if (!current.awaitingDayChoice) return
        val sessionId = current.ongoing?.sessionId
        val epochDay = current.missedDayEpochDay
        _state.update { it.copy(awaitingDayChoice = false, finishing = true) }
        viewModelScope.launch {
            if (useMissedDay && sessionId != null && epochDay != null) {
                try {
                    workoutRepository.moveSessionToDate(sessionId, LocalDate.ofEpochDay(epochDay))
                } catch (e: Exception) {
                    _message.value = application.localizedString(
                        R.string.session_error_move_day,
                        "Não foi possível ajustar o dia do treino",
                    )
                }
            }
            _state.update {
                it.copy(
                    finishing = false,
                    finished = true,
                    petReaction = null,
                )
            }
        }
    }

    /** O balão da reação atual terminou o tempo na tela (a UI limpa pelo id). */
    fun consumePetReaction(id: Long) {
        _state.update { current ->
            if (current.petReaction?.id == id) current.copy(petReaction = null) else current
        }
    }

    /** Toque único no pet: fala de incentivo variada sem sair do lugar. */
    fun onPetTapped() {
        val variant = petTapVariant % PET_TAP_VARIANT_COUNT
        petTapVariant += 1
        publishPetReaction(PetReactionKind.TAP, variant)
    }

    /** Called once when the rest countdown reaches zero (snackbar + haptic). */
    fun reportRestDone() {
        if (!restDoneNotified) {
            restDoneNotified = true
            _message.value = application.localizedString(R.string.session_rest_done, "Descanso concluído")
        }
        publishPetReaction(PetReactionKind.REST_DONE)
    }

    fun clearMessage() {
        _message.value = null
    }

    /**
     * Loads the running session into the state. The exercises are the
     * copies taken at session start (`getSessionExercises`), so later
     * ficha edits can never change what is being executed; exercise
     * names resolve through the catalog including deactivated rows,
     * falling back to a placeholder only for a hand-edited database.
     */
    private suspend fun loadOngoing(sessionId: Long, missedDayEpochDay: Long? = null) {
        try {
            val session = workoutRepository.getSessionById(sessionId)
            if (session == null) {
                _state.update { it.copy(loaded = true, starting = false, ongoing = null) }
                _message.value = application.localizedString(R.string.session_not_found, "Sessão não encontrada")
                return
            }
            val sessionExercises = workoutRepository.getSessionExercises(sessionId)
            val exercisesById = exerciseRepository
                .getExercisesByIds(sessionExercises.map { it.exerciseId })
                .associateBy { it.id }
            val setsByLine = workoutRepository.getSetsForSession(sessionId)
            val exercises = sessionExercises.map { line ->
                OngoingExercise(
                    sessionExerciseId = line.id,
                    exercise = exercisesById[line.exerciseId]
                        ?: Exercise(
                            id = line.exerciseId,
                            name = application.localizedString(
                                R.string.session_exercise_fallback,
                                "Exercício %1\$d",
                                line.exerciseId,
                            ),
                        ),
                    sets = setsByLine[line.id].orEmpty(),
                )
            }
            val templateName = session.templateName
                ?: session.templateId
                    ?.let {
                        workoutRepository.getTemplateById(it)?.name
                            ?: application.localizedString(R.string.template_fallback_name, "Ficha #%1\$d", it)
                    }
                ?: application.localizedString(R.string.session_free_workout, "Treino livre")
            // "Repeat last time": seed each exercise's first set form
            // with its last performance from a previous session.
            val seededDrafts = exercises.associate { line ->
                val previous = runCatching {
                    workoutRepository.getLastSetForExercise(line.exercise.id, sessionId)
                }.getOrNull()
                line.sessionExerciseId to seedDraftFrom(previous)
            }
            // Rest targets per session exercise, taken from the ficha
            // lines (only positive targets are kept).
            val restByExerciseId = session.templateId
                ?.let { templateId ->
                    runCatching { workoutRepository.getTemplateExercises(templateId) }
                        .getOrDefault(emptyList())
                }
                .orEmpty()
                .mapNotNull { line -> line.restSeconds?.let { line.exerciseId to it } }
                .toMap()
            val restTargets = sessionExercises
                .mapNotNull { line ->
                    restByExerciseId[line.exerciseId]
                        ?.takeIf { it > 0 }
                        ?.let { line.id to it }
                }
                .toMap()
            baselineExerciseIds = exercises.map { it.exercise.id }
            _state.value = WorkoutSessionUiState(
                loaded = true,
                ongoing = OngoingSession(
                    sessionId = sessionId,
                    templateId = session.templateId,
                    templateName = templateName,
                    startedAt = session.startedAt,
                    exercises = exercises,
                ),
                drafts = seededDrafts,
                restTargets = restTargets,
                exercisesChangedFromTemplate = false,
                missedDayEpochDay = missedDayEpochDay,
            )
        } catch (e: Exception) {
            _state.update { it.copy(loaded = true, starting = false, ongoing = null) }
            _message.value = application.localizedString(R.string.session_error_load, "Erro ao carregar o treino")
        }
    }

    /** Drops the undo affordance (snackbar dismissed without tapping). */
    fun clearUndoCandidate() {
        _undoCandidate.value = null
    }

    /**
     * Deletes the set just logged and restores the draft the user had
     * typed, so an accidental "Registrar série" costs one tap to fix.
     */
    fun undoLastSet() {
        val candidate = _undoCandidate.value ?: return
        _undoCandidate.value = null
        viewModelScope.launch {
            try {
                workoutRepository.deleteSet(candidate.setId)
                _state.update { current ->
                    current.copy(
                        ongoing = current.ongoing?.let { ongoingState ->
                            ongoingState.copy(
                                exercises = ongoingState.exercises.map { e ->
                                    if (e.sessionExerciseId == candidate.sessionExerciseId) {
                                        e.copy(sets = removeSetAndResequence(e.sets, candidate.setId))
                                    } else {
                                        e
                                    }
                                },
                            )
                        },
                        drafts = current.drafts +
                            (candidate.sessionExerciseId to candidate.draftBeforeLog),
                    )
                }
            } catch (e: Exception) {
                _message.value = application.localizedString(
                    R.string.session_error_undo_set,
                    "Não foi possível desfazer a série",
                )
            }
        }
    }

    fun deleteSet(setId: Long) {
        val ongoing = _state.value.ongoing ?: return
        val target = ongoing.exercises.firstOrNull { exercise -> exercise.sets.any { it.id == setId } }
            ?: return
        if (_undoCandidate.value?.setId == setId) _undoCandidate.value = null
        viewModelScope.launch {
            try {
                workoutRepository.deleteSet(setId)
                _state.update { current ->
                    val remaining = removeSetAndResequence(target.sets, setId)
                    val currentDraft = current.drafts[target.sessionExerciseId] ?: SetDraft()
                    current.copy(
                        ongoing = current.ongoing?.let { currentOngoing ->
                            currentOngoing.copy(
                                exercises = currentOngoing.exercises.map { exercise ->
                                    if (exercise.sessionExerciseId == target.sessionExerciseId) {
                                        exercise.copy(sets = remaining)
                                    } else {
                                        exercise
                                    }
                                },
                            )
                        },
                        drafts = if (remaining.isEmpty()) {
                            current.drafts
                        } else {
                            current.drafts + (
                                target.sessionExerciseId to currentDraft.copy(
                                    weightKg = formatDecimalValue(lastWeightForPrefill(remaining)),
                                )
                                )
                        },
                    )
                }
            } catch (e: Exception) {
                _message.value = e.message ?: application.localizedString(
                    R.string.session_error_delete_set,
                    "Não foi possível excluir a série",
                )
            }
        }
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
                WorkoutSessionViewModel(
                    container.workoutRepository,
                    container.exerciseRepository,
                    container.dailyRepository,
                    container.settingsRepository,
                    application,
                )
            }
        }
    }
}
