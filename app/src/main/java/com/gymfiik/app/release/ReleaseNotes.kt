package com.gymfiik.app.release

enum class ReleaseNotesDecision { RECORD_CURRENT, SHOW, NONE }

internal val CURRENT_RELEASE_NOTES = listOf(
    "Desafios pessoais de 7, 14 ou 28 dias (treinos, água, tarefas ou volume) com marcos pagos em 25%, 50%, 75% e 100%.",
    "Sequência semanal amigável: conta semanas batendo a meta, com congelamentos ganhos — uma semana difícil não zera tudo.",
    "Companheiro evolutivo no Perfil: ele cresce com a sua constância e ganha acessórios; bata a meta semanal e abra o baú da semana.",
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
