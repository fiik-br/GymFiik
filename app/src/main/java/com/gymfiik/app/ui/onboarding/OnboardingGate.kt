package com.gymfiik.app.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gymfiik.app.repository.SettingsRepository
import com.gymfiik.app.ui.theme.LocalAccentColor
import kotlinx.coroutines.flow.combine

/**
 * Já passou pela configuração inicial alguma vez? Vale a flag atual ou
 * o registro por versão das 0.1.7–0.1.10 (quem pulou/concluiu lá não vê
 * a tela de novo só porque o app atualizou).
 */
internal fun onboardingAlreadyCompleted(completed: Boolean, legacyVersion: Int): Boolean =
    completed || legacyVersion > 0

/**
 * Configuração inicial **uma única vez na vida do aparelho**: na
 * primeira abertura ela aparece; concluir ou pular grava a flag e
 * nenhuma atualização futura a reabre.
 *
 * A flag é **coletada reativamente** (não lida uma única vez): quando
 * a própria tela de onboarding grava a conclusão — no botão final
 * "Começar" ou em "Pular configuração" — este gate reage na hora e
 * mostra o app, sem precisar fechar e reabrir.
 */
@Composable
fun OnboardingGate(
    repository: SettingsRepository,
    onLanguageChange: (com.gymfiik.app.ui.theme.AppLanguage) -> Unit = {},
    content: @Composable () -> Unit,
) {
    val completed by combine(
        repository.onboardingCompleted,
        repository.onboardingCompletedVersion,
    ) { flag, legacy -> onboardingAlreadyCompleted(flag, legacy) }
        .collectAsStateWithLifecycle(initialValue = null)
    // Quem atualiza sem ter escolhido os dias de treino vê só essa
    // pergunta, com a mesma cara da configuração inicial.
    val trainingMask by repository.trainingWeekdaysMask.collectAsStateWithLifecycle(initialValue = 0)

    when {
        completed == null -> Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(color = LocalAccentColor.current)
        }
        completed == true && trainingMask == 0 -> TrainingDaysSetupScreen(repository = repository)
        completed == true -> content()
        else -> OnboardingScreen(
            repository = repository,
            onLanguageChange = onLanguageChange,
        )
    }
}
