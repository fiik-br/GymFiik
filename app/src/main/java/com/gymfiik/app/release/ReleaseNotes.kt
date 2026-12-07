package com.gymfiik.app.release

enum class ReleaseNotesDecision { RECORD_CURRENT, SHOW, NONE }

internal val CURRENT_RELEASE_NOTES = listOf(
    "Verificação de atualizações nas releases: aviso dentro do app quando houver versão nova.",
    "O aviso mostra as novidades da release, pode ser dispensado por versão e desativado em Configurações.",
    "Atualizar baixa o APK da release com conferência de pacote, versão e assinatura, e abre o instalador.",
    "INTERNET agora só é usada para verificar/baixar atualizações; treinos e métricas continuam no aparelho.",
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
