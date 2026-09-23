package com.gymfiik.app.domain.model

data class ValidationResult(val valid: Boolean, val message: String? = null)

fun validateExerciseInput(name: String): ValidationResult =
    if (name.isBlank()) ValidationResult(false, "Nome do exercício é obrigatório")
    else ValidationResult(true)
