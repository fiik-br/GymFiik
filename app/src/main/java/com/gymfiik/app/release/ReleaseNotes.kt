package com.gymfiik.app.release

enum class ReleaseNotesDecision { RECORD_CURRENT, SHOW, NONE }

internal val CURRENT_RELEASE_NOTES = listOf(
    "Novo: o pet da sessão tem mais reações — comenta o tipo de série, a primeira série e cada 5 séries, reage à metade e ao fim do descanso e responde ao toque.",
    "O balão de fala do pet fica mais tempo na tela a cada série concluída e ao finalizar o treino.",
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
