package com.gymfiik.app.release

enum class ReleaseNotesDecision { RECORD_CURRENT, SHOW, NONE }

internal val CURRENT_RELEASE_NOTES = listOf(
    "Correção: o app não trava mais ao abrir a tela de treino com o companheiro da sessão — a pet agora usa a factory correta e abre sempre.",
    "Novo: comece a ficha de um dia anterior e, ao concluir, escolha se o treino conta para o dia perdido ou para hoje — vale para o histórico e para a métrica de comparação.",
    "Aviso: se o Play Protect marcar o APK como nocivo, é falso positivo — o app não pede permissões novas e a instalação só ocorre com a sua permissão.",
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
