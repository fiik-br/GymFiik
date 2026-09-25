package com.gymfiik.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.gymfiik.app.ui.theme.GymSurfaceGlass
import com.gymfiik.app.ui.theme.GymSurfaceStroke

/**
 * Default card: still soft, but no longer a "balloon". Use this for content
 * that must really stand out (heroes, featured stats).
 */
@Composable
fun GymFiikGlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    cornerShape: Shape = RoundedCornerShape(16.dp),
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(cornerShape)
            .let { clickableModifier -> if (onClick != null) clickableModifier.clickable(onClick = onClick) else clickableModifier },
        shape = cornerShape,
        color = GymSurfaceGlass,
        border = BorderStroke(1.dp, GymSurfaceStroke),
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content,
        )
    }
}

/**
 * Squared list panel: single container for stacked rows. Avoids the
 * card-per-item look — rows inside should be separated with
 * [GymFiikPanelDivider].
 */
@Composable
fun GymFiikPanel(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = GymSurfaceGlass,
        border = BorderStroke(1.dp, GymSurfaceStroke),
    ) {
        Column(content = content)
    }
}

@Composable
fun GymFiikPanelDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        color = GymSurfaceStroke,
    )
}

/**
 * Flat row for use inside [GymFiikPanel]. Squared look, no extra card
 * chrome, optional click.
 */
@Composable
fun GymFiikPanelRow(
    onClick: (() -> Unit)? = null,
    verticalPadding: Dp = 14.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .let { m -> if (onClick != null) m.clickable(onClick = onClick) else m }
            .padding(horizontal = 16.dp, vertical = verticalPadding),
        content = content,
    )
}
