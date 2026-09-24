package com.gymfiik.app.domain.model

data class ValidationResult(val valid: Boolean, val message: String? = null)

fun validateExerciseInput(name: String): ValidationResult =
    if (name.isBlank()) ValidationResult(false, "Nome do exercício é obrigatório")
    else ValidationResult(true)

/**
 * Spec (Ficha): "nome obrigatório". Used by the ficha form for
 * immediate feedback and re-checked by the repository before
 * persisting.
 */
fun validateWorkoutTemplateInput(name: String): ValidationResult =
    if (name.isBlank()) ValidationResult(false, "Nome da ficha é obrigatório")
    else ValidationResult(true)

/**
 * Target rules of one exercise line inside a ficha (spec: "definir
 * alvo de séries/reps/descanso"). Targets are optional guidance, but
 * when filled they must be usable: positive séries/reps, a reps
 * range with min ≤ max and a non-negative rest.
 */
fun validateTemplateExerciseTargets(
    targetSets: Int?,
    targetRepsMin: Int?,
    targetRepsMax: Int?,
    restSeconds: Int?
): ValidationResult {
    if (targetSets != null && targetSets < 1) {
        return ValidationResult(false, "Séries devem ser maiores que zero")
    }
    if (targetRepsMin != null && targetRepsMin < 1) {
        return ValidationResult(false, "Repetições mínimas devem ser maiores que zero")
    }
    if (targetRepsMax != null && targetRepsMax < 1) {
        return ValidationResult(false, "Repetições máximas devem ser maiores que zero")
    }
    if (targetRepsMin != null && targetRepsMax != null && targetRepsMin > targetRepsMax) {
        return ValidationResult(false, "Repetições mínimas não podem exceder as máximas")
    }
    if (restSeconds != null && restSeconds < 0) {
        return ValidationResult(false, "Descanso não pode ser negativo")
    }
    return ValidationResult(true)
}
