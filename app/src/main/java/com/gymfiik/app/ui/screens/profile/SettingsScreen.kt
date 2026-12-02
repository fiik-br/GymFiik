package com.gymfiik.app.ui.screens.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle as collectAsState
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gymfiik.app.BuildConfig
import com.gymfiik.app.ui.components.GitHubLink
import com.gymfiik.app.ui.components.GymFiikPanel
import com.gymfiik.app.ui.components.GymFiikPanelDivider
import com.gymfiik.app.ui.components.GymFiikPanelRow
import com.gymfiik.app.ui.components.GymFiikSectionHeader
import com.gymfiik.app.ui.screens.tabs.AccentPickerSheet
import com.gymfiik.app.ui.screens.tabs.ProfileViewModel
import com.gymfiik.app.ui.screens.tabs.ThemeModeSheet
import com.gymfiik.app.ui.theme.AccentOptions
import com.gymfiik.app.ui.theme.ThemeMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenAutoBackup: () -> Unit,
    viewModel: ProfileViewModel = viewModel(factory = ProfileViewModel.Factory),
) {
    val accentArgb by viewModel.currentAccentArgb.collectAsState(
        initialValue = AccentOptions.GRAFITE.argb,
    )
    val themeMode by viewModel.currentThemeMode.collectAsState(
        initialValue = ThemeMode.LIGHT,
    )
    val blockScreenCapture by viewModel.blockScreenCapture.collectAsState(initialValue = false)
    val blockOnLaunch by viewModel.blockOnLaunch.collectAsState(initialValue = false)
    var showAccentPicker by remember { mutableStateOf(false) }
    var showThemeModePicker by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text("Configurações") },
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
            GymFiikSectionHeader(title = "Aparência")
            GymFiikPanel {
                GymFiikPanelRow(onClick = { showThemeModePicker = true }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Tema", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Claro, escuro ou seguir o dispositivo",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = themeMode.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                GymFiikPanelDivider()
                GymFiikPanelRow(onClick = { showAccentPicker = true }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Cor do app", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Mudar a cor padrão",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = AccentOptions.resolve(accentArgb).label,
                            style = MaterialTheme.typography.labelLarge,
                            color = AccentOptions.resolve(accentArgb).color,
                        )
                    }
                }
            }

            GymFiikSectionHeader(title = "Privacidade")
            GymFiikPanel {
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
                            Text("Bloquear print da tela", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Impede capturas e o preview de recentes. Vale na próxima abertura.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = blockScreenCapture,
                            onCheckedChange = viewModel::setBlockScreenCapture,
                        )
                    }
                }
                GymFiikPanelDivider()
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
                            Text("Bloquear entrada no app", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Pede a credencial do aparelho ao abrir. Vale na próxima abertura.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = blockOnLaunch,
                            onCheckedChange = viewModel::setBlockOnLaunch,
                        )
                    }
                }
            }

            GymFiikSectionHeader(title = "Dados")
            GymFiikPanel {
                GymFiikPanelRow(onClick = onOpenBackup) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Backup e restauração", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Leve seus dados para outro aparelho com um arquivo criptografado.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                GymFiikPanelDivider()
                GymFiikPanelRow(onClick = onOpenAutoBackup) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Backup automático (Drive)", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Escolha uma pasta e o app salva seus dados sozinho, sem internet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            GymFiikSectionHeader(title = "Sobre o GymFiik")
            GymFiikPanel {
                GymFiikPanelRow {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Versão", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = BuildConfig.VERSION_NAME,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                GymFiikPanelDivider()
                GymFiikPanelRow {
                    GitHubLink()
                }
            }
        }
    }

    if (showAccentPicker) {
        AccentPickerSheet(
            currentArgb = accentArgb,
            onPick = { argb ->
                viewModel.setAccent(argb)
                showAccentPicker = false
            },
            onDismiss = { showAccentPicker = false },
        )
    }

    if (showThemeModePicker) {
        ThemeModeSheet(
            current = themeMode,
            onPick = { mode ->
                viewModel.setThemeMode(mode)
                showThemeModePicker = false
            },
            onDismiss = { showThemeModePicker = false },
        )
    }
}
