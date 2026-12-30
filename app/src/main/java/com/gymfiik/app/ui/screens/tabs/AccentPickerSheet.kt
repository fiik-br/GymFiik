package com.gymfiik.app.ui.screens.tabs

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gymfiik.app.R
import com.gymfiik.app.domain.model.SPECIAL_ACCENTS
import com.gymfiik.app.ui.theme.AccentOptions
import com.gymfiik.app.ui.util.accentOptionLabel
import com.gymfiik.app.ui.util.specialAccentLabel

/**
 * "Cor do app" picker: the accent presets. Picking one persists
 * immediately and recolors buttons, highlights, cards and charts on the spot.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccentPickerSheet(
    currentArgb: Int,
    rankingLevelIndex: Int = 24,
    onPick: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                stringResource(R.string.accent_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(bottom = 8.dp),
            )
            Text(
                stringResource(R.string.accent_choose_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp),
            )
            Text(
                stringResource(R.string.accent_pass_specials),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
            )
            SPECIAL_ACCENTS.forEachIndexed { index, special ->
                if (index > 0) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                }
                val unlocked = rankingLevelIndex >= special.requiredLevelIndex
                val selected = special.argb == currentArgb
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = unlocked) { onPick(special.argb) }
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .background(
                                androidx.compose.ui.graphics.Color(special.argb),
                                CircleShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (selected) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(MaterialTheme.colorScheme.surface, CircleShape),
                            )
                        }
                    }
                    Text(
                        text = specialAccentLabel(special),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                        color = if (selected) androidx.compose.ui.graphics.Color(special.argb)
                        else MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (unlocked) {
                            if (selected) stringResource(R.string.theme_selected)
                            else stringResource(R.string.accent_available)
                        } else {
                            stringResource(R.string.accent_unlocked_level, special.requiredLevelIndex + 1)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            AccentOptions.entries.forEachIndexed { index, option ->
                if (index > 0) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                }
                val selected = option.argb == currentArgb
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPick(option.argb) }
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .background(option.color, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (selected) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(
                                        MaterialTheme.colorScheme.surface,
                                        CircleShape,
                                    ),
                            )
                        }
                    }
                    Text(
                        accentOptionLabel(option),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                        color = if (selected) option.color else MaterialTheme.colorScheme.onSurface,
                    )
                    if (selected) {
                        Text(
                            stringResource(R.string.theme_selected),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        Box(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
