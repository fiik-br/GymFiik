package com.gymfiik.app.ui.screens.backup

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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle as collectAsState
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gymfiik.app.data.backup.AutoBackupFiles
import com.gymfiik.app.data.backup.BackupPasswordPolicy
import com.gymfiik.app.ui.components.FilterObscuredTouches
import com.gymfiik.app.ui.components.GymFiikPanel
import com.gymfiik.app.ui.components.GymFiikPanelDivider
import com.gymfiik.app.ui.components.GymFiikPanelRow
import com.gymfiik.app.ui.components.GymFiikPrimaryButton
import com.gymfiik.app.ui.components.GymFiikSectionHeader
import com.gymfiik.app.ui.theme.LocalAccentColor

/**
 * Configuração do backup automático: o usuário escolhe uma pasta do Drive uma
 * única vez e o WorkManager grava ali um `.gfk` criptografado na frequência
 * escolhida. Sem conta do Google dentro do app: o seletor do sistema cuida
 * da pasta e o provedor do Drive cuida da sincronização. (INTERNET só é
 * usada na verificação de atualizações das releases.)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutoBackupScreen(
    onBack: () -> Unit,
    viewModel: AutoBackupViewModel = viewModel(factory = AutoBackupViewModel.Factory),
) {
    val state by viewModel.state.collectAsState()
    FilterObscuredTouches()
    val accent = LocalAccentColor.current

    val folderPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { uri -> viewModel.onFolderSelected(uri) }

    var showPasswordDialog by remember { mutableStateOf(false) }
    var showIntervalDialog by remember { mutableStateOf(false) }
    var passwordInput by remember { mutableStateOf("") }
    var passwordConfirm by remember { mutableStateOf("") }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text("Backup automático") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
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
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                "Escolha uma pasta no Google Drive (ou outro local do aparelho). " +
                    "O app salva um backup criptografado lá sozinho, na frequência " +
                    "que você escolher. No backup, nada sobe direto pelo app: quem sincroniza a " +
                    "pasta é o próprio Drive.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            GymFiikSectionHeader(title = "Agendamento")
            GymFiikPanel {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    GymFiikPanelRow {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text("Salvar automaticamente", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Grava um backup na pasta escolhida",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(checked = state.enabled, onCheckedChange = viewModel::setEnabled)
                        }
                    }
                    GymFiikPanelDivider()
                    GymFiikPanelRow(onClick = { folderPicker.launch(null) }) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Pasta no Drive", style = MaterialTheme.typography.titleMedium)
                            Text(
                                state.folderLabel ?: "Nenhuma pasta escolhida",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    GymFiikPanelDivider()
                    GymFiikPanelRow(onClick = { showIntervalDialog = true }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Frequência", style = MaterialTheme.typography.titleMedium)
                            Text(
                                autoBackupIntervalLabel(state.intervalDays),
                                style = MaterialTheme.typography.labelLarge,
                                color = accent,
                            )
                        }
                    }
                    GymFiikPanelDivider()
                    GymFiikPanelRow(
                        onClick = {
                            passwordInput = ""
                            passwordConfirm = ""
                            showPasswordDialog = true
                        },
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Senha do backup", style = MaterialTheme.typography.titleMedium)
                            Text(
                                if (state.hasPassword) {
                                    "Definida · guardada cifrada no cofre do aparelho"
                                } else {
                                    "Não definida — necessária para criptografar"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (state.hasPassword) {
                        TextButton(onClick = viewModel::clearPassword) {
                            Text("Remover senha", color = MaterialTheme.colorScheme.error)
                        }
                    }
                    state.message?.let { message ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                message,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (state.isError) MaterialTheme.colorScheme.error else accent,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = viewModel::consumeMessage) { Text("OK") }
                        }
                    }
                    GymFiikPrimaryButton(
                        text = "Salvar agora",
                        onClick = viewModel::runNow,
                        enabled = state.enabled && state.hasPassword && state.folderUri != null,
                    )
                }
            }

            GymFiikSectionHeader(title = "Último backup")
            GymFiikPanel {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        state.lastRunLabel ?: "Nenhum backup automático ainda.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        "O app mantém os ${AutoBackupFiles.MAX_FILES} arquivos " +
                            "mais recentes na pasta. Outros arquivos lá " +
                            "nunca são apagados.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showPasswordDialog) {
        AlertDialog(
            onDismissRequest = { showPasswordDialog = false },
            title = { Text("Senha do backup automático") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Guarde essa senha: ela abre os backups automáticos em qualquer aparelho.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = { passwordInput = it },
                        label = { Text("Senha") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        supportingText = {
                            Text("Mínimo de ${BackupPasswordPolicy.MIN_LENGTH} caracteres.")
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = passwordConfirm,
                        onValueChange = { passwordConfirm = it },
                        label = { Text("Confirmar senha") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.setPassword(passwordInput, passwordConfirm)
                        passwordInput = ""
                        passwordConfirm = ""
                        showPasswordDialog = false
                    },
                ) { Text("Salvar senha") }
            },
            dismissButton = {
                TextButton(onClick = { showPasswordDialog = false }) { Text("Cancelar") }
            },
        )
    }

    if (showIntervalDialog) {
        AlertDialog(
            onDismissRequest = { showIntervalDialog = false },
            title = { Text("Frequência") },
            text = {
                Column {
                    listOf(1, 3, 7).forEach { days ->
                        TextButton(
                            onClick = {
                                viewModel.setIntervalDays(days)
                                showIntervalDialog = false
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(autoBackupIntervalLabel(days))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showIntervalDialog = false }) { Text("Cancelar") }
            },
        )
    }
}
