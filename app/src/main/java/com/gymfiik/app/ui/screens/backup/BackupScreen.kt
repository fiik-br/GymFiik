package com.gymfiik.app.ui.screens.backup

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle as collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gymfiik.app.R
import com.gymfiik.app.data.backup.BackupIntake
import com.gymfiik.app.data.backup.BackupPasswordPolicy
import com.gymfiik.app.ui.components.FilterObscuredTouches
import com.gymfiik.app.ui.components.GymFiikPanel
import com.gymfiik.app.ui.components.GymFiikPrimaryButton
import com.gymfiik.app.ui.components.GymFiikSectionHeader
import com.gymfiik.app.ui.theme.LocalAccentColor

/**
 * Backup & restore: one password-protected document carries everything
 * (fichas, treinos, métricas e fotos) to another device. Export writes
 * an AES-256-GCM encrypted file via the system picker and can share it
 * through any app; import requires the same password and, after an
 * honest confirmation, replaces the data of this device.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupScreen(
    onBack: () -> Unit,
    viewModel: BackupViewModel = viewModel(factory = BackupViewModel.Factory),
) {
    val state by viewModel.state.collectAsState()
    FilterObscuredTouches()
    val accent = LocalAccentColor.current
    val context = LocalContext.current

    var exportPassword by remember { mutableStateOf("") }
    var exportConfirm by remember { mutableStateOf("") }
    var importPassword by remember { mutableStateOf("") }

    val createDocumentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri -> viewModel.writeTo(uri) }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> viewModel.loadDocument(uri) }

    // Document ready -> open the system save picker.
    LaunchedEffect(state.readyBackup) {
        if (state.readyBackup != null) {
            createDocumentLauncher.launch(state.suggestedFileName)
        }
    }

    // A backup shared by another app (ACTION_SEND) starts loaded, including
    // a second share delivered while this screen is already composed.
    val intakeRevision by BackupIntake.revision.collectAsState()
    LaunchedEffect(intakeRevision) {
        BackupIntake.consumePending()?.let { uri -> viewModel.loadDocument(uri) }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.backup_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.common_back))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                "Seus dados vivem neste aparelho. Um backup criptografado leva " +
                    "tudo — fichas, treinos, métricas e fotos — para outro aparelho, " +
                    "e só abre com a senha que você escolher. A senha não é salva " +
                    "em lugar nenhum: se esquecer, o arquivo não abre.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            // -------------------------------------------------- Export
            GymFiikSectionHeader(title = stringResource(R.string.backup_export))
            GymFiikPanel {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedTextField(
                        value = exportPassword,
                        onValueChange = { exportPassword = it },
                        label = { Text(stringResource(R.string.backup_password)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        supportingText = {
                            Text(stringResource(R.string.backup_password_min, BackupPasswordPolicy.MIN_LENGTH))
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = exportConfirm,
                        onValueChange = { exportConfirm = it },
                        label = { Text(stringResource(R.string.backup_confirm_password)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    state.message?.takeIf { state.isError && !state.messageFromImport }?.let { msg ->
                        Text(
                            msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    GymFiikPrimaryButton(
                        text = if (state.busyOperation == BackupOperation.GENERATE) {
                            stringResource(R.string.backup_generating)
                        } else {
                            stringResource(R.string.backup_create_file)
                        },
                        onClick = { viewModel.export(exportPassword, exportConfirm) },
                        enabled = state.busyOperation == null,
                    )
                    state.shareableFile?.let { file ->
                        OutlinedButton(
                            onClick = {
                                val uri = FileProvider.getUriForFile(
                                    context,
                                    "${context.packageName}.fileprovider",
                                    file,
                                )
                                val send = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/octet-stream"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(
                                    Intent.createChooser(send, "Enviar backup"),
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(stringResource(R.string.backup_share))
                        }
                    }
                }
            }

            // -------------------------------------------------- Import
            GymFiikSectionHeader(title = stringResource(R.string.backup_import))
            GymFiikPanel {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            // */*: o arquivo pode chegar por qualquer app com
                            // outro mime atribuído (WhatsApp, e-mail, Drive).
                            openDocumentLauncher.launch(arrayOf("*/*"))
                        },
                        enabled = state.busyOperation == null,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.backup_open_file))
                    }
                    if (state.documentLoaded) {
                        OutlinedTextField(
                            value = importPassword,
                            onValueChange = { importPassword = it },
                            label = { Text(stringResource(R.string.backup_password)) },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    // Import messages show even when the file failed to
                    // load — that is exactly when the user needs them.
                    state.message.takeIf { state.messageFromImport }?.let { msg ->
                        Text(
                            msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (state.isError) MaterialTheme.colorScheme.error else accent,
                        )
                    }
                    if (state.documentLoaded) {
                        GymFiikPrimaryButton(
                            text = when (state.busyOperation) {
                                BackupOperation.VALIDATE -> "Validando..."
                                BackupOperation.RESTORE -> "Restaurando..."
                                else -> "Restaurar"
                            },
                            onClick = { viewModel.validatePassword(importPassword) },
                            enabled = state.busyOperation == null,
                        )
                    }
                    state.restoredMessage?.let { msg ->
                        Text(
                            msg,
                            style = MaterialTheme.typography.titleSmall,
                            color = accent,
                        )
                        TextButton(onClick = { viewModel.consumeRestoredMessage() }) {
                            Text(stringResource(R.string.common_ok))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    // ---------------------------------------------- Success + confirm
    state.savedMessage?.let { msg ->
        AlertDialog(
            onDismissRequest = { viewModel.consumeSavedMessage() },
            title = { Text(stringResource(R.string.backup_saved_title)) },
            text = { Text(msg) },
            confirmButton = {
                TextButton(onClick = { viewModel.consumeSavedMessage() }) { Text(stringResource(R.string.common_ok)) }
            },
        )
    }

    state.pendingRestore?.let { pending ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissRestore() },
            title = { Text(stringResource(R.string.backup_replace_all_q)) },
            text = {
                FilterObscuredTouches()
                Text(
                    stringResource(R.string.backup_replace_counts, pending.templates, pending.sessions, pending.metrics, pending.photos),
                )
            },
            confirmButton = {
                TextButton(onClick = { viewModel.applyRestore() }) {
                    Text(stringResource(R.string.backup_replace_confirm), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissRestore() }) { Text(stringResource(R.string.common_cancel)) }
            },
        )
    }
}
