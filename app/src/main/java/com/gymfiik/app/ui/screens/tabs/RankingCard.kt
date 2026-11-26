package com.gymfiik.app.ui.screens.tabs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.gymfiik.app.domain.model.RankingProgress
import com.gymfiik.app.ui.components.GymFiikPanel
import com.gymfiik.app.ui.theme.LocalAccentColor
import java.text.NumberFormat
import java.util.Locale

@Composable
fun RankingCard(
    progress: RankingProgress,
    modifier: Modifier = Modifier,
) {
    var showExplanation by remember { mutableStateOf(false) }
    val accent = LocalAccentColor.current

    GymFiikPanel(modifier = modifier) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "RANKING PESSOAL",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = progress.current.label,
                        style = MaterialTheme.typography.headlineMedium,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = accent.copy(alpha = 0.14f),
                ) {
                    Text(
                        text = "Beta",
                        style = MaterialTheme.typography.labelLarge,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
            LinearProgressIndicator(
                progress = { progress.fraction },
                modifier = Modifier.fillMaxWidth(),
                color = accent,
            )
            Text(
                text = if (progress.next == null) {
                    "Você chegou ao nível máximo."
                } else {
                    "${formatRankingPoints(progress.pointsToNext ?: 0)} pontos para ${progress.next.label}"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "${formatRankingPoints(progress.totalPoints)} pontos",
                    style = MaterialTheme.typography.bodyMedium,
                )
                TextButton(onClick = { showExplanation = true }) {
                    Text("Como funciona")
                }
            }
        }
    }

    if (showExplanation) {
        AlertDialog(
            onDismissRequest = { showExplanation = false },
            title = { Text("Como funciona o ranking") },
            text = {
                Text(
                    "Cada série concluída soma carga × repetições. Cada repetição dá 1% " +
                        "a mais, até 20%. Séries sem carga não entram.\n\n" +
                        "O cálculo usa todo o histórico e não soma pontos de novo ao abrir " +
                        "o app. É uma progressão de uso, não uma avaliação de força física."
                )
            },
            confirmButton = {
                TextButton(onClick = { showExplanation = false }) { Text("Fechar") }
            },
        )
    }
}

private fun formatRankingPoints(points: Long): String =
    NumberFormat.getIntegerInstance(Locale.forLanguageTag("pt-BR")).format(points)
