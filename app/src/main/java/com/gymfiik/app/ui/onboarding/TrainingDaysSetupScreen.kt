package com.gymfiik.app.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gymfiik.app.R
import com.gymfiik.app.domain.model.TrainingWeekdays
import com.gymfiik.app.repository.SettingsRepository
import com.gymfiik.app.ui.theme.LocalAccentColor
import kotlinx.coroutines.launch

/**
 * Pergunta única para quem já tem o app: quantos dias da semana treina.
 * Ao salvar a resposta, o [OnboardingGate] reage e libera o app — nada
 * de refazer a configuração inicial inteira.
 */
@Composable
fun TrainingDaysSetupScreen(repository: SettingsRepository) {
    val accent = LocalAccentColor.current
    val scope = rememberCoroutineScope()
    val mask by repository.trainingWeekdaysMask.collectAsStateWithLifecycle(initialValue = 0)

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(accent.copy(alpha = 0.10f), Color.Transparent, accent.copy(alpha = 0.06f)),
                    ),
                ),
        )
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Spacer(Modifier.height(64.dp))
            Text(
                stringResource(R.string.onboarding_training_days_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Text(
                stringResource(R.string.onboarding_training_days_sub),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            TrainingDaysCountPicker(selectedCount = TrainingWeekdays.countOf(mask)) { count ->
                scope.launch {
                    repository.setTrainingWeekdaysMask(TrainingWeekdays.suggestedMask(count))
                }
            }
        }
    }
}

/** Chips 1–7 de quantidade de dias; usado no onboarding e na tela de atualização. */
@Composable
internal fun TrainingDaysCountPicker(selectedCount: Int, onPick: (Int) -> Unit) {
    val accent = LocalAccentColor.current
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        (1..7).forEach { count ->
            val selected = selectedCount == count
            Surface(
                modifier = Modifier
                    .clickable { onPick(count) }
                    .border(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant,
                        shape = RoundedCornerShape(12.dp),
                    ),
                shape = RoundedCornerShape(12.dp),
                color = if (selected) accent.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant,
            ) {
                Text(
                    "$count",
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}