package com.gymfiik.app.ui.screens.recovery

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.gymfiik.app.R
import com.gymfiik.app.ui.components.FilterObscuredTouches
import com.gymfiik.app.ui.components.GymFiikPrimaryButton

/** Shown while the encrypted database is being opened after unlock. */
@Composable
fun DatabaseLoadingScreen(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.recovery_opening),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Recovery gate for a database that could not be opened.
 *
 * The database file is never deleted automatically. The user can retry
 * (the Keystore may be temporarily unavailable) or explicitly start a
 * restore: the current encrypted file is archived under
 * `files/database_recovery` and a fresh database receives the `.gfk`.
 */
@Composable
fun DatabaseRecoveryScreen(
    keyFailure: Boolean,
    restoring: Boolean,
    restoreError: String?,
    onRetry: () -> Unit,
    onRestoreBackup: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(enabled = true) {}
    FilterObscuredTouches()
    var confirmingRestore by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(R.string.recovery_failed_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = if (keyFailure) {
                "A chave que protege o banco não pôde ser desbloqueada. " +
                    "Isso pode acontecer se a chave do Android Keystore foi " +
                    "invalidada ou restaurada de outro aparelho."
            } else {
                "O banco de dados não pôde ser aberto."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.recovery_data_safe),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(32.dp))
        GymFiikPrimaryButton(
            text = stringResource(R.string.recovery_retry),
            onClick = onRetry,
            enabled = !restoring,
        )
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedButton(
            onClick = { confirmingRestore = true },
            modifier = Modifier.fillMaxWidth(),
            enabled = !restoring,
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Text(if (restoring) "Preparando..." else "Restaurar backup")
        }

        restoreError?.let { message ->
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.recovery_restore_hint),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }

    if (confirmingRestore) {
        AlertDialog(
            onDismissRequest = { if (!restoring) confirmingRestore = false },
            title = { Text(stringResource(R.string.recovery_restore_title)) },
            text = {
                FilterObscuredTouches()
                Text(
                    "Para receber o backup, o app precisa criar um banco novo. " +
                        "O banco atual será arquivado no armazenamento privado do " +
                        "app e não será apagado, mas não poderá ser aberto sem a " +
                        "chave original. Tenha o arquivo .gfk e a senha em mãos."
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !restoring,
                    onClick = {
                        confirmingRestore = false
                        onRestoreBackup()
                    },
                ) {
                    Text(stringResource(R.string.recovery_choose_backup))
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !restoring,
                    onClick = { confirmingRestore = false },
                ) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }
}
