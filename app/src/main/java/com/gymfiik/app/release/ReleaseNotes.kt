package com.gymfiik.app.release

enum class ReleaseNotesDecision { RECORD_CURRENT, SHOW, NONE }

internal val CURRENT_RELEASE_NOTES = listOf(
    "Tela Treinos redesenhada: foto, data, saudação e selo de sequência no topo.",
    "Card \"Treino do dia\" com prévia dos exercícios e botão para iniciar.",
    "Áreas rápidas com Cronômetro, Carga 1RM, Histórico e Exercícios.",
    "Card \"Última métrica\" com volume, variação e peso/duração/séries.",
    "Fichas ativas com badge, contagem e barra de progresso.",
    "Navegação inferior com ícones e rótulos.",
    "Cor do app agora recolore o tema todo; padrão cinza grafite.",
    "Modo escuro: claro, escuro ou seguir o dispositivo (padrão).",
    "Exercícios padrão ganham ícone animado colorido por grupo muscular.",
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
