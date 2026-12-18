package com.gymfiik.app.release

enum class ReleaseNotesDecision { RECORD_CURRENT, SHOW, NONE }

internal val CURRENT_RELEASE_NOTES = listOf(
    "Novo: escolha quantos dias da semana você treina — a sequência não se perde nos dias de descanso.",
    "Novo: o XP ganho (tarefas, baús e desafios) agora evolui o seu Companheiro.",
    "Correção: Treinos e cargas mostra Dia, Semana, Mês e Ano direitinho.",
    "Novo: UI de criar desafio e de perfil reorganizadas; desafios pessoais também podem ser removidos em Configurações.",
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
