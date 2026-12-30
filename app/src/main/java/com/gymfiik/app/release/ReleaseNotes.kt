package com.gymfiik.app.release

enum class ReleaseNotesDecision { RECORD_CURRENT, SHOW, NONE }

internal val CURRENT_RELEASE_NOTES = listOf(
    "Novo: as mensagens que ainda apareciam em português agora seguem o idioma escolhido nos 7 idiomas — avisos de backup, treino, exercícios, histórico, perfil, recuperação do banco e ferramentas.",
    "Exportar métricas em CSV agora confirma quando o arquivo é salvo, avisa em caso de erro e mostra uma orientação quando ainda não há medidas.",
    "Correções: o aviso de descanso concluído aparece uma única vez por descanso e alguns nomes de exercícios do catálogo foram corrigidos.",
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
