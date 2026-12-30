package com.gymfiik.app.ui.util

import android.app.Application
import androidx.annotation.StringRes
import com.gymfiik.app.R
import java.util.Locale

/**
 * Localized string for ViewModels that can be constructed without an
 * [Application] in pure unit tests: prefers the app resources when
 * available and falls back to the Portuguese default otherwise.
 */
internal fun Application?.localizedString(
    @StringRes id: Int,
    fallback: String,
    vararg args: Any,
): String = when {
    this != null -> getString(id, *args)
    args.isEmpty() -> fallback
    else -> String.format(Locale.forLanguageTag("pt-BR"), fallback, *args)
}

private val MAX_LENGTH_PATTERN = Regex("^(.+): máximo de (\\d+) caracteres$")
private val FORBIDDEN_CHARS_PATTERN = Regex("^(.+): caracteres não permitidos$")

/**
 * Translates the known Portuguese validation messages produced by the
 * pure domain layer ([com.gymfiik.app.domain.model.ValidationResult] and
 * set parsing) into the app language when an [Application] is available.
 * Unknown messages are returned unchanged.
 */
internal fun Application?.localizedValidationMessage(message: String?): String? {
    if (message == null) return null
    val app = this ?: return message

    MAX_LENGTH_PATTERN.matchEntire(message)?.let { match ->
        val label = app.localizedFieldLabel(match.groupValues[1])
        return app.getString(
            R.string.validation_max_length,
            label,
            match.groupValues[2].toInt(),
        )
    }
    FORBIDDEN_CHARS_PATTERN.matchEntire(message)?.let { match ->
        val label = app.localizedFieldLabel(match.groupValues[1])
        return app.getString(R.string.validation_forbidden_chars, label)
    }

    val key = when (message) {
        "Nome do exercício é obrigatório" -> R.string.validation_exercise_name_required
        "Nome da ficha é obrigatório" -> R.string.validation_template_name_required
        "Séries devem ser maiores que zero" -> R.string.validation_sets_positive
        "Repetições mínimas devem ser maiores que zero" -> R.string.validation_reps_min_positive
        "Repetições máximas devem ser maiores que zero" -> R.string.validation_reps_max_positive
        "Repetições mínimas não podem exceder as máximas" -> R.string.validation_reps_range
        "Descanso não pode ser negativo" -> R.string.validation_rest_negative
        "Carga deve ser um número finito" -> R.string.validation_weight_finite
        "Carga não pode ser negativa" -> R.string.validation_weight_negative
        "RPE deve estar entre 1 e 10" -> R.string.validation_rpe_range
        "Informe as repetições (número maior que zero)" -> R.string.validation_reps_required
        "Repetições devem ser maiores que zero" -> R.string.validation_reps_positive
        "Informe a carga em kg (use 0 para peso corporal)" -> R.string.validation_weight_required
        "Valores da série inválidos" -> R.string.validation_set_invalid
        "Informe o nome da tarefa" -> R.string.validation_task_name_required
        "XP inválido" -> R.string.validation_task_xp_invalid
        "Dias da semana inválidos" -> R.string.validation_weekdays_invalid
        "Quantidade inválida" -> R.string.validation_amount_invalid
        "Informe o nome do desafio" -> R.string.validation_challenge_name_required
        "O nome do desafio é muito longo" -> R.string.validation_challenge_name_too_long
        "O alvo do desafio precisa ser maior que zero" -> R.string.validation_challenge_target_positive
        "Duração inválida" -> R.string.validation_duration_invalid
        "Meta semanal inválida" -> R.string.validation_weekly_goal_invalid
        "A ficha precisa de pelo menos um exercício" -> R.string.validation_template_needs_exercise
        "Adicione pelo menos um exercício à ficha" -> R.string.template_error_need_exercise
        "Ficha inválida" -> R.string.template_invalid
        "Observações inválidas" -> R.string.validation_invalid_notes
        "Alvo inválido" -> R.string.validation_invalid_target
        "Séries de treinos concluídos não podem ser excluídas" -> R.string.validation_set_delete_finished
        "Só é possível remarcar um treino concluído" -> R.string.validation_reschedule_finished
        "Esta sessão já foi concluída" -> R.string.validation_session_finished
        "Sessão não encontrada" -> R.string.session_not_found
        "Ficha não encontrada" -> R.string.template_error_not_found
        "Exercício não encontrado" -> R.string.exercise_error_not_found
        "Exercício inválido" -> R.string.exercise_error_invalid
        "Registro corporal inválido" -> R.string.metrics_error_invalid_entry
        "Informe pelo menos uma medida ou peso" -> R.string.metrics_error_at_least_one
        else -> null
    }
    return if (key == null) message else app.getString(key)
}

private fun Application.localizedFieldLabel(label: String): String = when (label) {
    "Nome do exercício" -> getString(R.string.validation_field_exercise_name)
    "Grupo muscular" -> getString(R.string.exercise_muscle_group)
    "Equipamento" -> getString(R.string.exercise_equipment)
    "Observações do exercício" -> getString(R.string.validation_field_exercise_notes)
    "Nome da ficha" -> getString(R.string.validation_field_template_name)
    "Observações da ficha" -> getString(R.string.validation_field_template_notes)
    "Observações" -> getString(R.string.exercise_notes)
    else -> label
}
