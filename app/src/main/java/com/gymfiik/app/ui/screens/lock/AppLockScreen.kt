package com.gymfiik.app.ui.screens.lock

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.gymfiik.app.ui.components.GymFiikPrimaryButton
import com.gymfiik.app.ui.theme.GymSurfaceGlass
import com.gymfiik.app.ui.theme.GymSurfaceStroke
import com.gymfiik.app.ui.theme.LocalAccentColor

/**
 * Full-screen gate shown while the app is locked. The prompt is started
 * automatically once; after a cancellation the button re-opens it.
 */
@Composable
fun AppLockScreen(
    onUnlock: () -> Unit,
    unlocking: Boolean,
    modifier: Modifier = Modifier,
) {
    // Back must not dismiss the lock gate.
    BackHandler(enabled = true) {}

    // Ignore touches that the system reports as coming through an obscured
    // window (tapjacking), and restore the previous value when unlocking.
    val view = LocalView.current
    DisposableEffect(view) {
        val previous = view.filterTouchesWhenObscured
        view.filterTouchesWhenObscured = true
        onDispose { view.filterTouchesWhenObscured = previous }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            modifier = Modifier.size(92.dp),
            shape = CircleShape,
            color = GymSurfaceGlass,
            border = BorderStroke(1.dp, GymSurfaceStroke),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "GF",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = LocalAccentColor.current,
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "GymFiik bloqueado",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Confirme sua identidade para acessar seus treinos e medidas.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(32.dp))
        GymFiikPrimaryButton(
            text = if (unlocking) "Desbloqueando..." else "Desbloquear",
            onClick = onUnlock,
            enabled = !unlocking,
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Use a biometria ou a senha do aparelho.",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

