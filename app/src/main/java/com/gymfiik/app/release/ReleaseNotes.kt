package com.gymfiik.app.release

enum class ReleaseNotesDecision { RECORD_CURRENT, SHOW, NONE }

internal val CURRENT_RELEASE_NOTES = listOf(
    "Companheiro com vida: o pet da sequência agora acompanha o treino — dá um pulinho a cada série registrada, comemora ao concluir e cresce dentro de cada estágio.",
    "Trocar de idioma pede reinício: um aviso claro reaplica o novo idioma em todas as telas e nos avisos do sistema.",
    "Correção: o botão final da configuração inicial agora leva ao app (antes ele continuava na tela de configuração).",
    "Logs do app seguem o idioma ativo, incluindo os avisos de backup.",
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
