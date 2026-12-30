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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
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
import com.gymfiik.app.R
import com.gymfiik.app.ui.util.rankingLevelLabel
import com.gymfiik.app.ui.util.rankingMedalLabel
import com.gymfiik.app.ui.util.rankingPerkLabel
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
    val rankingCd = stringResource(R.string.ranking_personal_cd, rankingLevelLabel(progress.current))

    GymFiikPanel(modifier = modifier) {
        Column(
            modifier = Modifier
                .clickable { showPass = true }
                .semantics {
                    role = Role.Button
                    contentDescription = rankingCd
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
                        text = stringResource(R.string.ranking_personal),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = rankingLevelLabel(progress.current),
                        style = MaterialTheme.typography.headlineMedium,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = accent.copy(alpha = 0.14f),
                ) {
                    Text(
                        text = stringResource(R.string.ranking_beta),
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
                    stringResource(R.string.ranking_max_level)
                } else {
                    stringResource(R.string.ranking_points_to_next, formatRankingPoints(progress.pointsToNext ?: 0), rankingLevelLabel(progress.next))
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
                    text = stringResource(R.string.ranking_points_total, formatRankingPoints(progress.totalPoints)),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(stringResource(R.string.ranking_view_pass), color = accent)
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
            Text(stringResource(R.string.ranking_pass_title), style = MaterialTheme.typography.titleLarge)
            Text(
                text = stringResource(R.string.ranking_progress_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.ranking_current_line, rankingLevelLabel(progress.current), formatRankingPoints(progress.totalPoints)),
                    style = MaterialTheme.typography.titleSmall,
                )
                if (progress.next != null) {
                    Text(
                        text = stringResource(R.string.ranking_missing, formatRankingPoints(progress.pointsToNext ?: 0)),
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
                text = stringResource(R.string.ranking_how_work),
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
                    val done = progress.totalPoints >= level.threshold
                    val state = when {
                        done -> stringResource(R.string.ranking_state_done)
                        level.index == progress.current.index -> stringResource(R.string.ranking_state_here)
                        else -> stringResource(R.string.ranking_state_soon)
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
                            if (done) {
                                Icon(
                                    Icons.Filled.Check,
                                    contentDescription = stringResource(R.string.medals_completed),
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
                                text = "${rankingLevelLabel(level)} · ${rankingMedalLabel(reward)}",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = rankingPerkLabel(reward),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = stringResource(R.string.ranking_points_value, formatRankingPoints(level.threshold)),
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
            ) { Text(stringResource(R.string.common_close)) }
        }
    }
}

private fun formatRankingPoints(points: Long): String =
    NumberFormat.getIntegerInstance(Locale.getDefault()).format(points)

/**
 * Vitrine de medalhas do perfil: a medalha atual em destaque e a coleção
 * completa em grade — conquistadas com gradiente e fita da faixa,
 * bloqueadas esmaecidas com cadeado. Tocar numa medalha mostra o que
 * ela é e o que falta para conquistá-la.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MedalShowcase(
    progress: RankingProgress,
    modifier: Modifier = Modifier,
    featuredLevelIndex: Int? = null,
    onToggleFeatured: (Int?) -> Unit = {},
) {
    val accent = LocalAccentColor.current
    val rewards = rankingRewards()
    val earned = rewards.count { progress.totalPoints >= it.level.threshold }
    var selectedIndex by remember { mutableStateOf<Int?>(null) }
    val currentReward = rewards.getOrNull(featuredLevelIndex ?: progress.current.index)
        ?: rewards[progress.current.index]
    // Vitrine enxuta: por padrão só a faixa de conquistadas; a grade
    // completa (25 medalhas) fica atrás do "ver todas".
    var expanded by remember { mutableStateOf(false) }
    val earnedRewards = rewards.filter { progress.totalPoints >= it.level.threshold }
    val completedCd = stringResource(R.string.medals_completed)
    val blockedCd = stringResource(R.string.medals_blocked)

    GymFiikPanel(modifier = modifier) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.medals_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = accent.copy(alpha = 0.14f),
                ) {
                    Text(
                        text = stringResource(R.string.medals_count_short, earned, rewards.size),
                        style = MaterialTheme.typography.labelMedium,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            // Medalha atual em destaque.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                MedalDisc(
                    reward = currentReward,
                    unlocked = true,
                    isCurrent = true,
                    size = 84.dp,
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = rankingLevelLabel(currentReward.level),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = rankingMedalLabel(currentReward),
                        style = MaterialTheme.typography.titleSmall,
                        color = tierColor(currentReward.level.tier),
                    )
                    Text(
                        text = rankingPerkLabel(currentReward),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    progress.next?.let { next ->
                        val nextReward = rewards[next.index]
                        Text(
                            text = stringResource(R.string.medals_next_short, rankingMedalLabel(nextReward), formatRankingPoints(progress.pointsToNext ?: 0)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } ?: Text(
                        text = stringResource(R.string.medals_max_level),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Text(
                text = stringResource(R.string.medals_earned_title),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(earnedRewards, key = { it.level.index }) { reward ->
                    val levelLabel = rankingLevelLabel(reward.level)
                    val medalLabel = rankingMedalLabel(reward)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier
                            .clickable { selectedIndex = reward.level.index }
                            .semantics {
                                contentDescription = "$levelLabel, $medalLabel. $completedCd"
                            },
                    ) {
                        MedalDisc(
                            reward = reward,
                            unlocked = true,
                            isCurrent = reward.level.index == progress.current.index,
                            size = 48.dp,
                        )
                        Text(
                            text = levelLabel,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                        )
                    }
                }
            }
            TextButton(onClick = { expanded = !expanded }) {
                Text(
                    if (expanded) stringResource(R.string.medals_show_less)
                    else stringResource(R.string.medals_view_all, rewards.size),
                )
            }

            if (expanded) rewards.chunked(5).forEach { rowRewards ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    rowRewards.forEach { reward ->
                        val unlocked = progress.totalPoints >= reward.level.threshold
                        val isCurrent = reward.level.index == progress.current.index
                        val levelLabel = rankingLevelLabel(reward.level)
                        val medalLabel = rankingMedalLabel(reward)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedIndex = reward.level.index }
                                .semantics {
                                    contentDescription =
                                        "$levelLabel, $medalLabel. " +
                                            if (unlocked) completedCd else blockedCd
                                },
                        ) {
                            MedalDisc(
                                reward = reward,
                                unlocked = unlocked,
                                isCurrent = isCurrent,
                                size = 52.dp,
                            )
                            Text(
                                text = levelLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (unlocked) MaterialTheme.colorScheme.onSurface
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                    repeat(5 - rowRewards.size) {
                        androidx.compose.foundation.layout.Spacer(modifier = Modifier.weight(1f))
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
            title = { Text(rankingMedalLabel(reward)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.medals_level_points, rankingLevelLabel(reward.level), formatRankingPoints(reward.level.threshold)),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(rankingPerkLabel(reward))
                    Text(
                        text = when {
                            unlocked && reward.level.index == progress.current.index ->
                                stringResource(R.string.ranking_medal_current)
                            unlocked -> stringResource(R.string.ranking_medal_earned)
                            else -> stringResource(R.string.ranking_medal_locked, formatRankingPoints(reward.level.threshold - progress.totalPoints))
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                Row {
                    TextButton(
                        onClick = {
                            onToggleFeatured(
                                if (reward.level.index == featuredLevelIndex) null
                                else if (unlocked) reward.level.index else null,
                            )
                            selectedIndex = null
                        },
                    ) {
                        Text(
                            if (reward.level.index == featuredLevelIndex) stringResource(R.string.medals_unpin)
                            else if (unlocked) stringResource(R.string.medals_pin_top) else stringResource(R.string.medals_pin),
                        )
                    }
                    TextButton(onClick = { selectedIndex = null }) { Text(stringResource(R.string.common_close)) }
                }
            },
        )
    }
}

/** Disco da medalha: gradiente da faixa, anel interno, fitas e brilho. */
@Composable
private fun MedalDisc(
    reward: com.gymfiik.app.domain.model.RankingReward,
    unlocked: Boolean,
    isCurrent: Boolean,
    size: androidx.compose.ui.unit.Dp,
) {
    val accent = LocalAccentColor.current
    val tier = reward.level.tier
    val baseColor = if (unlocked) tierColor(tier) else MaterialTheme.colorScheme.surfaceVariant
    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.TopCenter,
    ) {
        // Fitas da medalha (atrás do disco, levemente rotacionadas).
        if (unlocked) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = size * 0.02f)
                    .size(width = size * 0.20f, height = size * 0.34f)
                    .rotate(-18f)
                    .clip(RoundedCornerShape(2.dp))
                    .background(tierColor(tier).copy(alpha = 0.75f)),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = size * 0.02f)
                    .size(width = size * 0.20f, height = size * 0.34f)
                    .rotate(18f)
                    .clip(RoundedCornerShape(2.dp))
                    .background(tierColor(tier).copy(alpha = 0.55f)),
            )
        }
        // Disco com gradiente radial, borda da faixa e brilho no topo.
        Box(
            modifier = Modifier
                .size(size * 0.78f)
                .align(Alignment.TopCenter)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = if (unlocked) {
                            listOf(
                                baseColor.copy(alpha = 0.95f),
                                baseColor.copy(alpha = 0.62f),
                                baseColor.copy(alpha = 0.85f),
                            )
                        } else {
                            listOf(
                                MaterialTheme.colorScheme.surfaceVariant,
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            )
                        },
                    ),
                )
                .border(
                    width = if (isCurrent) 2.5.dp else 1.dp,
                    color = if (isCurrent) accent else baseColor.copy(alpha = if (unlocked) 0.8f else 0.4f),
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (unlocked) {
                Text(
                    text = reward.level.division.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White.copy(alpha = 0.95f),
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                )
            } else {
                Icon(
                    Icons.Filled.Lock,
                    contentDescription = stringResource(R.string.medals_blocked),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier.size(size * 0.34f),
                )
            }
        }
    }
}
