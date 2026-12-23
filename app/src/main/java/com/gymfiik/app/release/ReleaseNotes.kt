package com.gymfiik.app.release

enum class ReleaseNotesDecision { RECORD_CURRENT, SHOW, NONE }

internal val CURRENT_RELEASE_NOTES = listOf(
    "Novo: marque cada série como Aquecimento, Principal, Back-off ou Falha.",
    "Novo: escolha em Configurações se séries de aquecimento contam para o ranking, XP, volume, recordes e progresso.",
    "Novo: o pet da sessão agora é arrastável, guarda a posição entre treinos e comemora com balão de fala.",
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
