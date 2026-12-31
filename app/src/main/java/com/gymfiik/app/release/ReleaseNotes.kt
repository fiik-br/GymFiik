package com.gymfiik.app.release

enum class ReleaseNotesDecision { RECORD_CURRENT, SHOW, NONE }

internal val CURRENT_RELEASE_NOTES = listOf(
    "Novo: o Histórico agora exporta os treinos concluídos em CSV e mostra a evolução por exercício com carga máxima, 1RM estimado e selo de recorde pessoal.",
    "Lembretes locais de treino nos dias das suas fichas e aviso quando você fica 7 dias sem um backup novo — opcionais, offline e ligados em Configurações.",
    "O descanso agora vibra e toca ao terminar, a tela fica ligada durante a sessão e o APK de release ficou menor (só arquiteturas ARM).",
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
