package com.gymfiik.app.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.gymfiik.app.repository.SettingsRepository
import com.gymfiik.app.ui.theme.LocalAccentColor
import kotlinx.coroutines.flow.first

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
 */
@Composable
fun OnboardingGate(
    repository: SettingsRepository,
    onLanguageChange: (com.gymfiik.app.ui.theme.AppLanguage) -> Unit = {},
    content: @Composable () -> Unit,
) {
    // Reage à flag: salvar a conclusão (ou pular) na própria tela tem
    // que remover o onboarding na hora — antes só a abertura do app
    // lia este valor, e o botão final da configuração inicial não
    // levava a lugar nenhum.
    val completed by produceState<Boolean?>(initialValue = null, repository) {
        val flag = repository.onboardingCompleted.first()
        val legacy = repository.onboardingCompletedVersion.first()
        value = onboardingAlreadyCompleted(flag, legacy)
    }

    when (completed) {
        null -> Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(color = LocalAccentColor.current)
        }
        true -> content()
        false -> OnboardingScreen(
            repository = repository,
            onLanguageChange = onLanguageChange,
        )
    }
}
