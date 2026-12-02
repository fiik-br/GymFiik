package com.gymfiik.app.release

enum class ReleaseNotesDecision { RECORD_CURRENT, SHOW, NONE }

internal val CURRENT_RELEASE_NOTES = listOf(
    "Backup automático no Drive: escolha a pasta e o app salva sozinho (todo dia, 3 dias ou semanal).",
    "Arquivos datados na pasta; o app mantém os 7 backups mais recentes.",
    "A senha do backup automático fica cifrada no cofre de chaves do aparelho.",
    "Sem INTERNET: quem sincroniza a pasta com o Drive é o próprio sistema.",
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
