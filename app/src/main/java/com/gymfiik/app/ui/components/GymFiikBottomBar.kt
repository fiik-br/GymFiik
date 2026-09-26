package com.gymfiik.app.ui.components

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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gymfiik.app.ui.navigation.AppTabDestination
import com.gymfiik.app.ui.theme.LocalAccentColor
import com.gymfiik.app.ui.theme.GymSurfaceGlass
import com.gymfiik.app.ui.theme.GymSurfaceStroke

/**
 * Square base bar: flush with the bottom of the screen, only a top hairline
 * separates it from the content. Each tab is a full square cell whose tap
 * area is the cell itself — no pill, no floating chrome.
 */
@Composable
fun GymFiikBottomBar(
    tabs: List<AppTabDestination>,
    currentRoute: String?,
    onTabSelected: (AppTabDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RectangleShape,
        color = GymSurfaceGlass,
    ) {
        Column {
            HorizontalDivider(color = GymSurfaceStroke)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEach { tab ->
                    val selected = currentRoute == tab.route
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onTabSelected(tab) }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) LocalAccentColor.current else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                            )
                            Box(
                                modifier = Modifier
                                    .size(4.dp)
                                    .background(
                                        color = if (selected) LocalAccentColor.current else Color.Transparent,
                                        shape = CircleShape,
                                    ),
                            )
                        }
                    }
                }
            }
        }
    }
}
