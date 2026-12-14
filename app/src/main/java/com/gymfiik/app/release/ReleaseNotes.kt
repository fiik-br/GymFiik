package com.gymfiik.app.release

enum class ReleaseNotesDecision { RECORD_CURRENT, SHOW, NONE }

internal val CURRENT_RELEASE_NOTES = listOf(
    "Coleção e identidade: molduras de perfil e títulos desbloqueáveis pelo ranking, medalha favorita fixada e cores especiais do passe.",
    "Sua jornada no Perfil: linha do tempo com primeiro treino, novos níveis e retornos — ao lado da retrospectiva do mês, pronta para compartilhar.",
    "Novo Log de versões em Sobre: todas as novidades e correções desde a 0.1.0, em uma janela animada.",
    "Aviso: se o Play Protect marcar o APK como nocivo, é falso positivo — o app só usa a biblioteca padrão do Android para buscar a atualização e a instalação só ocorre com a sua permissão.",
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
