package com.gymfiik.app.release

enum class ReleaseNotesDecision { RECORD_CURRENT, SHOW, NONE }

internal val CURRENT_RELEASE_NOTES = listOf(
    "As abas Água e Tarefas agora ficam na tela inicial (aba Treinos), ao deslizar para o lado.",
    "Medalhas do passe de recompensas com visual novo no Perfil: destaque atual e coleção completa.",
    "Aviso: se o Play Protect marcar o APK como nocivo, é falso positivo — o app só usa a biblioteca padrão do Android para buscar a atualização e a instalação só ocorre com a sua permissão.",
    "A configuração inicial continua aparecendo uma única vez, nunca a cada atualização.",
    "Verificação de atualizações agora pode checar até 8 vezes por dia (padrão 4), ajustável em Configurações.",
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
