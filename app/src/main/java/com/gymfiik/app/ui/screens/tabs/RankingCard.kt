package com.gymfiik.app.ui.screens.tabs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.gymfiik.app.domain.model.RankTier
import com.gymfiik.app.domain.model.RankingProgress
import com.gymfiik.app.domain.model.rankingRewards
import com.gymfiik.app.ui.components.GymFiikPanel
import com.gymfiik.app.ui.theme.LocalAccentColor
import java.text.NumberFormat
import java.util.Locale

private fun tierColor(tier: RankTier): Color = when (tier) {
    RankTier.BRONZE -> Color(0xFFB08D57)
    RankTier.PRATA -> Color(0xFF9AA3B2)
    RankTier.OURO -> Color(0xFFE3B341)
    RankTier.PLATINA -> Color(0xFF8AD8D0)
    RankTier.DIAMANTE -> Color(0xFF7CC4FF)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RankingCard(
    progress: RankingProgress,
    modifier: Modifier = Modifier,
) {
    var showPass by remember { mutableStateOf(false) }
    val accent = LocalAccentColor.current

    GymFiikPanel(modifier = modifier) {
        Column(
            modifier = Modifier
                .clickable { showPass = true }
                .semantics {
                    role = Role.Button
                    contentDescription = "Ranking pessoal ${progress.current.label}. " +
                        "Toque para ver o passe de recompensas."
                }
                .padding(16.dp),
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
                Text("Ver passe de recompensas", color = accent)
            }
        }
    }

    if (showPass) {
        RankingPassSheet(
            progress = progress,
            onDismiss = { showPass = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RankingPassSheet(
    progress: RankingProgress,
    onDismiss: () -> Unit,
) {
    val accent = LocalAccentColor.current
    val rewards = rankingRewards()
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Passe de recompensas", style = MaterialTheme.typography.titleLarge)
            Text(
                text = "Progressão pessoal por volume treinado. Cada nível libera uma " +
                    "recompensa visual (medalha e moldura) — o topo é conquista de " +
                    "constância ao longo de meses, não de umas poucas sessões.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "${progress.current.label} · ${formatRankingPoints(progress.totalPoints)} pontos",
                    style = MaterialTheme.typography.titleSmall,
                )
                if (progress.next != null) {
                    Text(
                        text = "Faltam ${formatRankingPoints(progress.pointsToNext ?: 0)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            LinearProgressIndicator(
                progress = { progress.fraction },
                modifier = Modifier.fillMaxWidth(),
                color = accent,
            )
            Text(
                text = "Como ganhar pontos: cada série soma 10% do volume " +
                    "(carga × repetições), com bônus de até 20% conforme as " +
                    "repetições. Só sessões concluídas contam, e o total é " +
                    "recalculado do histórico — abrir o app nunca duplica pontos.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(rewards, key = { it.level.index }) { reward ->
                    val level = reward.level
                    val state = when {
                        progress.totalPoints >= level.threshold -> "Concluído"
                        level.index == progress.current.index -> "Você está aqui"
                        else -> "Em breve"
                    }
                    val isCurrent = level.index == progress.current.index
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isCurrent) accent.copy(alpha = 0.12f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            )
                            .border(
                                width = if (isCurrent) 2.dp else 0.dp,
                                color = if (isCurrent) accent else Color.Transparent,
                                shape = RoundedCornerShape(12.dp),
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(tierColor(level.tier).copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (state == "Concluído") {
                                Icon(
                                    Icons.Filled.Check,
                                    contentDescription = "Concluído",
                                    tint = tierColor(level.tier),
                                    modifier = Modifier.size(20.dp),
                                )
                            } else {
                                Text(
                                    text = level.division.toString(),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = tierColor(level.tier),
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${level.label} · ${reward.medal}",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = reward.perk,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = formatRankingPoints(level.threshold) + " pts",
                                style = MaterialTheme.typography.labelMedium,
                            )
                            Text(
                                text = state,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isCurrent) accent
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.End),
            ) { Text("Fechar") }
        }
    }
}

private fun formatRankingPoints(points: Long): String =
    NumberFormat.getIntegerInstance(Locale.forLanguageTag("pt-BR")).format(points)

/**
 * Vitrine de medalhas do perfil: todas as medalhas do passe em uma
 * fileira — ganhas com a cor da faixa, bloqueadas esmaecidas. Tocar
 * numa medalha mostra o que ela é e o que falta para conquistá-la.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MedalShowcase(
    progress: RankingProgress,
    modifier: Modifier = Modifier,
) {
    val accent = LocalAccentColor.current
    val rewards = rankingRewards()
    val earned = rewards.count { progress.totalPoints >= it.level.threshold }
    var selectedIndex by remember { mutableStateOf<Int?>(null) }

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
                Text(
                    text = "MEDALHAS",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "$earned de ${rewards.size}",
                    style = MaterialTheme.typography.labelLarge,
                    color = accent,
                )
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                itemsIndexed(rewards, key = { index, _ -> index }) { index, reward ->
                    val unlocked = progress.totalPoints >= reward.level.threshold
                    val isCurrent = reward.level.index == progress.current.index
                    val color = tierColor(reward.level.tier)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .width(64.dp)
                            .clickable { selectedIndex = index }
                            .semantics {
                                contentDescription =
                                    "${reward.level.label}, ${reward.medal}. " +
                                        if (unlocked) "Conquistada." else "Bloqueada."
                            },
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(
                                    if (unlocked) color.copy(alpha = 0.28f)
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                )
                                .border(
                                    width = if (isCurrent) 2.dp else 1.dp,
                                    color = if (isCurrent) accent else color.copy(alpha = if (unlocked) 0.7f else 0.3f),
                                    shape = CircleShape,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (unlocked) {
                                Text(
                                    text = reward.level.division.toString(),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = color,
                                )
                            } else {
                                Icon(
                                    Icons.Filled.Lock,
                                    contentDescription = "Bloqueada",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Text(
                            text = reward.level.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (unlocked) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }

    selectedIndex?.let { index ->
        val reward = rewards[index]
        val unlocked = progress.totalPoints >= reward.level.threshold
        AlertDialog(
            onDismissRequest = { selectedIndex = null },
            title = { Text(reward.medal) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "${reward.level.label} · ${formatRankingPoints(reward.level.threshold)} pontos",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(reward.perk)
                    Text(
                        text = when {
                            unlocked && reward.level.index == progress.current.index ->
                                "Sua medalha atual. Continue treinando para a próxima."
                            unlocked -> "Já conquistada. Ela fica na sua vitrine para sempre."
                            else -> "Faltam ${formatRankingPoints(reward.level.threshold - progress.totalPoints)} pontos. " +
                                "Some séries concluídas e tarefas diárias ao seu ranking."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedIndex = null }) { Text("Fechar") }
            },
        )
    }
}
