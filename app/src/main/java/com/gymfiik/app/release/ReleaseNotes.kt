package com.gymfiik.app.release

enum class ReleaseNotesDecision { RECORD_CURRENT, SHOW, NONE }

internal val CURRENT_RELEASE_NOTES = listOf(
    "Treino do dia: escolha o dia da semana e a ficha; a ficha pode se repetir só nos dias marcados (ao editar a ficha).",
    "Durante o treino dá para adicionar e remover exercícios; ao finalizar, você escolhe manter a ficha original ou atualizar com o treino de hoje.",
    "Cores do tema claro e escuro mais equilibradas para cada cor do app; botão de configurações visível no escuro.",
    "Ranking pessoal mais equilibrado (progressão de meses) e passe de recompensas ao tocar no cartão.",
)

internal fun releaseNotesDecision(
    lastSeen: Int?,
    current: Int,
    isUpgrade: Boolean = false,
): ReleaseNotesDecision = when {
    lastSeen == null && isUpgrade -> ReleaseNotesDecision.SHOW
    lastSeen == null -> ReleaseNotesDecision.RECORD_CURRENT
    lastSeen < current -> ReleaseNotesDecision.SHOW
    else -> ReleaseNotesDecision.NONE
}
