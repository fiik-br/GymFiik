package com.gymfiik.app.ui.screens.body

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.gymfiik.app.GymFiikApplication
import com.gymfiik.app.R
import com.gymfiik.app.domain.model.BodyMetricEntry
import com.gymfiik.app.domain.model.Sex
import com.gymfiik.app.repository.SettingsRepository
import com.gymfiik.app.repository.BodyMetricsRepository
import com.gymfiik.app.repository.validateBodyMetricEntry
import com.gymfiik.app.ui.components.formatDecimalValue
import com.gymfiik.app.ui.util.localizedString
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Editable field of the body metric form (each field updates in
 * isolation). [label] doubles as the form field label and as the
 * field name in validation messages.
 */
enum class BodyMetricField(val label: String) {
    WEIGHT_KG("Peso (kg)"),
    BODY_FAT_PERCENT("Gordura corporal (%)"),
    CHEST_CM("Peito (cm)"),
    WAIST_CM("Cintura (cm)"),
    HIP_CM("Quadril (cm)"),
    LEFT_ARM_CM("Braço esquerdo (cm)"),
    RIGHT_ARM_CM("Braço direito (cm)"),
    LEFT_THIGH_CM("Coxa esquerda (cm)"),
    RIGHT_THIGH_CM("Coxa direita (cm)"),
    NOTES("Observações"),
}

/** Localized validation copy; defaults keep the historical Portuguese messages (tests). */
data class BodyMetricErrorStrings(
    val fieldLabels: Map<BodyMetricField, String> = BodyMetricField.entries.associateWith { it.label },
    val mustBeNumber: String = "%1\$s deve ser um número",
    val mustBeFinite: String = "%1\$s deve ser um número finito",
    val mustBePositive: String = "%1\$s deve ser maior que zero",
    val mustBeAtMost: String = "%1\$s deve ser no máximo %2\$s",
    val atLeastOne: String = "Informe pelo menos uma medida ou peso",
    val invalidEntry: String = "Registro corporal inválido",
    val saveFailed: String = "Erro ao salvar a medida",
)

/**
 * Raw body metric form text. Values stay raw while typing and are
 * only parsed/validated on "Salvar" (invalid numeric fields surface
 * after the tap, not on every keystroke); blank means "not measured"
 * and persists as null.
 */
data class BodyMetricDraft(
    val weightKg: String = "",
    val bodyFatPercent: String = "",
    val chestCm: String = "",
    val waistCm: String = "",
    val hipCm: String = "",
    val leftArmCm: String = "",
    val rightArmCm: String = "",
    val leftThighCm: String = "",
    val rightThighCm: String = "",
    val notes: String = "",
)

/** Returns the draft with [field] set to [value]; all other fields untouched. */
fun BodyMetricDraft.withField(field: BodyMetricField, value: String): BodyMetricDraft =
    when (field) {
        BodyMetricField.WEIGHT_KG -> copy(weightKg = value)
        BodyMetricField.BODY_FAT_PERCENT -> copy(bodyFatPercent = value)
        BodyMetricField.CHEST_CM -> copy(chestCm = value)
        BodyMetricField.WAIST_CM -> copy(waistCm = value)
        BodyMetricField.HIP_CM -> copy(hipCm = value)
        BodyMetricField.LEFT_ARM_CM -> copy(leftArmCm = value)
        BodyMetricField.RIGHT_ARM_CM -> copy(rightArmCm = value)
        BodyMetricField.LEFT_THIGH_CM -> copy(leftThighCm = value)
        BodyMetricField.RIGHT_THIGH_CM -> copy(rightThighCm = value)
        BodyMetricField.NOTES -> copy(notes = value)
    }

/** Result of parsing a [BodyMetricDraft] into a repository-ready entry. */
internal sealed interface BodyMetricDraftParse {
    /** Ready-to-save entry: parsed metrics, blank fields as null, mandatory date. */
    data class Valid(val entry: BodyMetricEntry) : BodyMetricDraftParse
    data class Invalid(val message: String) : BodyMetricDraftParse
}

/**
 * Whether the form accepts another save tap: not while one is in
 * flight, and never again after a completed save. The screen pops
 * back on [BodyMetricFormState.saved], and a second tap during that
 * pop transition must not duplicate the entry (registry is
 * append-only, so a duplicate could not even be removed afterwards).
 */
internal fun canSubmitBodyMetricForm(state: BodyMetricFormState): Boolean =
    !state.saving && !state.saved

/**
 * Parses/validates the form draft before the repository re-checks it
 * (`BodyMetricsRepository.addEntry`). Decimals accept the pt-BR comma
 * ("82,5") as well as the dot; a filled metric must be a usable
 * number (greater than zero — zero means "not measured", leave it
 * blank — and body fat also at most 100). Finally the shipped
 * [validateBodyMetricEntry] enforces the spec rule: besides the
 * mandatory [date] (non-null by type and never clearable in the
 * form), at least one physical field must be filled — notes alone
 * are not enough.
 */
internal fun parseBodyMetricDraft(date: LocalDate, draft: BodyMetricDraft, errorStrings: BodyMetricErrorStrings = BodyMetricErrorStrings()): BodyMetricDraftParse {
    var error: String? = null

    // Blank → null ("not measured"); the first invalid field wins.
    fun metric(field: BodyMetricField, text: String, maximum: Double? = null): Double? {
        if (error != null) return null
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return null
        val value = trimmed.replace(',', '.').toDoubleOrNull()
        val label = errorStrings.fieldLabels[field] ?: field.label
        if (value == null) {
            error = errorStrings.mustBeNumber.format(label)
            return null
        }
        if (!value.isFinite()) {
            error = errorStrings.mustBeFinite.format(label)
            return null
        }
        if (value <= 0.0) {
            error = errorStrings.mustBePositive.format(label)
            return null
        }
        if (maximum != null && value > maximum) {
            error = errorStrings.mustBeAtMost.format(label, formatDecimalValue(maximum))
            return null
        }
        return value
    }

    val entry = BodyMetricEntry(
        date = date,
        weightKg = metric(BodyMetricField.WEIGHT_KG, draft.weightKg),
        bodyFatPercent = metric(
            BodyMetricField.BODY_FAT_PERCENT, draft.bodyFatPercent, maximum = 100.0
        ),
        chestCm = metric(BodyMetricField.CHEST_CM, draft.chestCm),
        waistCm = metric(BodyMetricField.WAIST_CM, draft.waistCm),
        hipCm = metric(BodyMetricField.HIP_CM, draft.hipCm),
        leftArmCm = metric(BodyMetricField.LEFT_ARM_CM, draft.leftArmCm),
        rightArmCm = metric(BodyMetricField.RIGHT_ARM_CM, draft.rightArmCm),
        leftThighCm = metric(BodyMetricField.LEFT_THIGH_CM, draft.leftThighCm),
        rightThighCm = metric(BodyMetricField.RIGHT_THIGH_CM, draft.rightThighCm),
        notes = draft.notes.trim().ifBlank { null },
    )

    error?.let { return BodyMetricDraftParse.Invalid(it) }

    val validation = validateBodyMetricEntry(entry)
    return if (validation.valid) {
        BodyMetricDraftParse.Valid(entry)
    } else {
        BodyMetricDraftParse.Invalid(
            when (validation.message) {
                null -> errorStrings.invalidEntry
                "Informe pelo menos uma medida ou peso" -> errorStrings.atLeastOne
                else -> validation.message
            },
        )
    }
}

/**
 * UI state of the body metric form. [date] is the mandatory entry date
 * (a new form starts on today and the picker can only change it,
 * never clear it); [draft] holds the raw field text; [formError]
 * carries the last parse/save failure; [saved] signals a completed
 * save so the screen can navigate back.
 */
data class BodyMetricFormState(
    val date: LocalDate = LocalDate.now(),
    val draft: BodyMetricDraft = BodyMetricDraft(),
    val formError: String? = null,
    val saving: Boolean = false,
    val saved: Boolean = false,
)

/**
 * ViewModel of the body metrics flow. The same class backs both
 * destinations, each navigation entry getting its own instance: the
 * list uses [entries], the form uses [formState] and the
 * date/field/save actions. All Room access goes through
 * [BodyMetricsRepository]; the registry is append-only (the spec's
 * Corpo actions only register and list), so there is no edit flow.
 */
class BodyMetricsViewModel(
    private val repository: BodyMetricsRepository,
    settingsRepository: SettingsRepository,
    private val application: Application? = null,
) : ViewModel() {

    /** Sexo escolhido; define a figura das métricas. */
    val sex: StateFlow<Sex> = settingsRepository.sex
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Sex.UNSPECIFIED)

    /** Every registered entry, most recent first; empty list until the first emission. */
    val entries: StateFlow<List<BodyMetricEntry>> = repository.observeEntries()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _formState = MutableStateFlow(BodyMetricFormState())
    val formState: StateFlow<BodyMetricFormState> = _formState.asStateFlow()

    /** Changes the mandatory entry date (only via the picker, never cleared). */
    fun updateDate(date: LocalDate) = _formState.update { it.copy(date = date, formError = null) }

    fun updateField(field: BodyMetricField, value: String) = _formState.update {
        it.copy(draft = it.draft.withField(field, value), formError = null)
    }

    /**
     * Parses the draft and saves through the repository (spec:
     * "além da data, pelo menos um campo físico deve ser preenchido" —
     * checked here for immediate feedback and re-checked by
     * `addEntry` as the last line of defense). On success signals
     * [BodyMetricFormState.saved] so the screen pops back; failures
     * record a message and keep everything the user typed. Further
     * taps are rejected while a save is in flight and after it
     * completed (see [canSubmitBodyMetricForm]), so the pop
     * transition can never duplicate the entry.
     */
    fun save(errorStrings: BodyMetricErrorStrings = BodyMetricErrorStrings()) {
        val state = _formState.value
        if (!canSubmitBodyMetricForm(state)) return
        when (val parsed = parseBodyMetricDraft(state.date, state.draft, errorStrings)) {
            is BodyMetricDraftParse.Invalid ->
                _formState.update { it.copy(formError = parsed.message) }
            is BodyMetricDraftParse.Valid -> {
                _formState.update { it.copy(saving = true, formError = null) }
                viewModelScope.launch {
                    try {
                        repository.addEntry(parsed.entry)
                        _formState.update { it.copy(saving = false, saved = true) }
                    } catch (e: IllegalArgumentException) {
                        _formState.update {
                            it.copy(
                                saving = false,
                                formError = e.message ?: errorStrings.invalidEntry,
                            )
                        }
                    } catch (e: Exception) {
                        _formState.update {
                            it.copy(
                                saving = false,
                                formError = application?.localizedString(
                                    R.string.metrics_error_save_failed,
                                    errorStrings.saveFailed,
                                ) ?: errorStrings.saveFailed,
                            )
                        }
                    }
                }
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
                BodyMetricsViewModel(
                    container.bodyMetricsRepository,
                    container.settingsRepository,
                    application = application as Application,
                )
            }
        }
    }
}
