package com.gymfiik.app.ui.onboarding

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gymfiik.app.BuildConfig
import com.gymfiik.app.repository.SettingsRepository

/**
 * Configuração inicial animada na primeira abertura: na 1ª instalação E
 * na 1ª abertura após atualizar para esta versão. Uma vez concluída
 * (ou pulada), registra a versão e não repete.
 */
@Composable
fun OnboardingGate(
    repository: SettingsRepository,
    content: @Composable () -> Unit,
) {
    val completedVersion by repository.onboardingCompletedVersion
        .collectAsStateWithLifecycle(initialValue = BuildConfig.VERSION_CODE)

    if (completedVersion >= BuildConfig.VERSION_CODE) {
        content()
    } else {
        OnboardingScreen(repository = repository)
    }
}
