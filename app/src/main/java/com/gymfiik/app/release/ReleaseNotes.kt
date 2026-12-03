package com.gymfiik.app.release

enum class ReleaseNotesDecision { RECORD_CURRENT, SHOW, NONE }

internal val CURRENT_RELEASE_NOTES = listOf(
    "Configuração inicial animada na 1ª instalação e na atualização: nome, idade, sexo, foto, banner, tema e cor.",
    "Nome, idade e sexo agora ficam salvos; editáveis em Configurações → Perfil ou no Perfil.",
    "Seu nome aparece na saudação da tela Treinos.",
    "Figura das métricas (Evolução) com versão homem e mulher, conforme sua escolha, e design renovado.",
    "Tudo pode ser pulado e alterado depois.",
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
