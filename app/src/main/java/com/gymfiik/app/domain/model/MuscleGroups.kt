package com.gymfiik.app.domain.model

/**
 * Grupos musculares usados pelo catálogo e pelos filtros do app (v5).
 * `Costas` foi renomeado para `Dorsais`; as seis áreas novas entram aqui
 * para manter um único vocabulário entre seed, backup e interface.
 */
val MUSCLE_GROUPS = listOf(
    "Peito", "Dorsais", "Lombar", "Ombro", "Trapézio", "Bíceps", "Tríceps",
    "Antebraço", "Pernas", "Glúteos", "Adutores", "Abdutores", "Panturrilha", "Core",
)

/** Traduz o grupo legado usado por versões antigas e por backups antigos. */
fun normalizeMuscleGroup(value: String): String =
    if (value == "Costas") "Dorsais" else value
