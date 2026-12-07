package com.gymfiik.app.release

enum class ReleaseNotesDecision { RECORD_CURRENT, SHOW, NONE }

internal val CURRENT_RELEASE_NOTES = listOf(
    "Compatibilidade ampliada para os Androids mais recentes (API 37).",
    "APK universal com bibliotecas para processadores de 32 e 64 bits (ARM e emuladores).",
    "Bibliotecas nativas alinhadas a 16 KB para aparelhos com páginas de 16 KB.",
    "Android 8.0 ou superior continua suportado.",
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
