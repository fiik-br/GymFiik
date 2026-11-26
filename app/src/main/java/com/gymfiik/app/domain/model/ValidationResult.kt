package com.gymfiik.app.domain.model

data class ValidationResult(val valid: Boolean, val message: String? = null)

/**
 * Tetos dos textos livres persistidos. Mantêm a UI e o banco previsíveis
 * e impedem que um texto colado (ou vindo de um backup adulterado)
 * cresça sem limite. Campos de nome são curtos; observações aceitam
 * algumas linhas.
 */
object TextLimits {
    const val NAME = 120
    const val NOTES = 1_000
}

/**
 * Caracteres de controle invisíveis usados para falsificar a leitura de
 * um texto (sobrescrita de direção, isolamento). São rejeitados em
 * nomes e observações — não há uso legítimo no app.
 */
private val BIDI_CONTROL_CHARS =
    "\u202A\u202B\u202C\u202D\u202E\u2066\u2067\u2068\u2069".toSet()

private fun Char.isForbiddenControl(allowLineBreaks: Boolean): Boolean =
    when {
        this == '\n' || this == '\r' || this == '\t' -> !allowLineBreaks
        this in BIDI_CONTROL_CHARS -> true
        else -> Character.isISOControl(this)
    }

private fun validateText(
    value: String,
    label: String,
    maxLength: Int,
    allowLineBreaks: Boolean,
): ValidationResult {
    if (value.length > maxLength) {
        return ValidationResult(
            false,
            "$label: máximo de $maxLength caracteres",
        )
    }
    if (value.any { it.isForbiddenControl(allowLineBreaks) }) {
        return ValidationResult(false, "$label: caracteres não permitidos")
    }
    return ValidationResult(true)
}

/**
 * Observações opcionais, com teto e sem caracteres de controle (quebras
 * de linha e tab são permitidas). [value] nulo ou vazio é válido.
 */
fun validateNotes(value: String?, label: String = "Observações"): ValidationResult {
    if (value == null) return ValidationResult(true)
    return validateText(value, label, TextLimits.NOTES, allowLineBreaks = true)
}

/**
 * Rótulo curto opcional (grupo muscular, equipamento): vazio é válido,
 * mas o texto preenchido respeita o teto de nome e não aceita controles
 * nem quebras de linha.
 */
fun validateShortText(value: String?, label: String): ValidationResult {
    if (value.isNullOrBlank()) return ValidationResult(true)
    return validateText(value, label, TextLimits.NAME, allowLineBreaks = false)
}

fun validateExerciseInput(
    name: String,
    notes: String? = null,
    primaryMuscleGroup: String? = null,
    equipment: String? = null,
): ValidationResult {
    if (name.isBlank()) return ValidationResult(false, "Nome do exercício é obrigatório")
    validateText(name, "Nome do exercício", TextLimits.NAME, allowLineBreaks = false)
        .takeIf { !it.valid }
        ?.let { return it }
    validateShortText(primaryMuscleGroup, "Grupo muscular")
        .takeIf { !it.valid }
        ?.let { return it }
    validateShortText(equipment, "Equipamento")
        .takeIf { !it.valid }
        ?.let { return it }
    return validateNotes(notes, "Observações do exercício")
}

/**
 * Spec (Ficha): "nome obrigatório". Used by the ficha form for
 * immediate feedback and re-checked by the repository before
 * persisting.
 */
fun validateWorkoutTemplateInput(
    name: String,
    notes: String? = null,
): ValidationResult {
    if (name.isBlank()) return ValidationResult(false, "Nome da ficha é obrigatório")
    validateText(name, "Nome da ficha", TextLimits.NAME, allowLineBreaks = false)
        .takeIf { !it.valid }
        ?.let { return it }
    return validateNotes(notes, "Observações da ficha")
}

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

/** Numeric boundary shared by the set form, repository and backup validator. */
fun validateWorkoutSetNumbers(weightKg: Double, rpe: Double?): ValidationResult {
    if (!weightKg.isFinite()) {
        return ValidationResult(false, "Carga deve ser um número finito")
    }
    if (weightKg < 0.0) {
        return ValidationResult(false, "Carga não pode ser negativa")
    }
    if (rpe != null && (!rpe.isFinite() || rpe !in 1.0..10.0)) {
        return ValidationResult(false, "RPE deve estar entre 1 e 10")
    }
    return ValidationResult(true)
}
