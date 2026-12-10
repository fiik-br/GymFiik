package com.gymfiik.app.release

enum class ReleaseNotesDecision { RECORD_CURRENT, SHOW, NONE }

internal val CURRENT_RELEASE_NOTES = listOf(
    "A configuração inicial agora aparece uma única vez: atualizar o app não a reabre.",
    "Dentro do treino, deslize para o lado: abas de Água e Tarefas ao lado dos exercícios.",
    "Crie tarefas diárias (tomar whey, creatina…) com dias da semana e XP pequeno no ranking; registre sua água do dia.",
    "Medalhas do passe de recompensas ganharam vitrine no Perfil.",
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
