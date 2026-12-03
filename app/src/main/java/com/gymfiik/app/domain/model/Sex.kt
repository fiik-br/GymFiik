package com.gymfiik.app.domain.model

/** Sexo escolhido pelo usuário; `UNSPECIFIED` = não informado. */
enum class Sex {
    HOMEM,
    MULHER,
    UNSPECIFIED;

    val label: String
        get() = when (this) {
            HOMEM -> "Homem"
            MULHER -> "Mulher"
            UNSPECIFIED -> "Não informar"
        }

    companion object {
        fun fromStorage(value: String?): Sex = entries.firstOrNull { it.name == value } ?: UNSPECIFIED
    }
}
