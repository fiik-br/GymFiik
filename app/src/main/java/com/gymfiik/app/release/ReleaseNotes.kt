package com.gymfiik.app.release

enum class ReleaseNotesDecision { RECORD_CURRENT, SHOW, NONE }

internal val CURRENT_RELEASE_NOTES = listOf(
    "Perfil mais leve: a vitrine de medalhas mostra suas conquistas numa faixa rolável e a grade completa só aparece ao tocar em ver todas.",
    "Água mais viva: atalhos de +200, +250 e +500 ml, valor personalizado, pulso com o total ao adicionar e gráfico da semana, do mês e do ano com a meta de 2.000 ml.",
    "Tarefas com animação ao concluir e roleta de XP ao criar (10, 25 ou 50, um terço de chance cada); até 5 tarefas por dia pagam XP e a virada do dia libera de novo.",
    "A última métrica da tela inicial agora segue a ficha do dia selecionado, comparando treino com treino da mesma ficha.",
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
