package com.gymfiik.app.release

enum class ReleaseNotesDecision { RECORD_CURRENT, SHOW, NONE }

internal val CURRENT_RELEASE_NOTES = listOf(
    "Arraste suas fichas ativas para escolher a ordem.",
    "Exclua exercícios personalizados e séries registradas por engano.",
    "Veja cada série em um cartão e acompanhe o descanso com mais clareza.",
    "Use o cronômetro e calcule sua carga 1RM pela tela inicial.",
    "Escolha nas configurações se quer bloquear print e entrada no app.",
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
