package com.gymfiik.app.ui.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle as collectAsState
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gymfiik.app.BuildConfig
import com.gymfiik.app.data.update.UPDATE_CHECKS_PER_DAY_OPTIONS
import com.gymfiik.app.ui.components.GitHubLink
import com.gymfiik.app.ui.components.GymFiikPanel
import com.gymfiik.app.ui.components.GymFiikPanelDivider
import com.gymfiik.app.ui.components.GymFiikPanelRow
import com.gymfiik.app.ui.components.GymFiikSectionHeader
import com.gymfiik.app.ui.components.formatDateTime
import com.gymfiik.app.ui.theme.LocalAccentColor
import com.gymfiik.app.ui.update.UpdateViewModel
import com.gymfiik.app.ui.screens.tabs.AccentPickerSheet
import com.gymfiik.app.ui.screens.tabs.ProfileViewModel
import com.gymfiik.app.ui.screens.tabs.ThemeModeSheet
import com.gymfiik.app.domain.model.PROFILE_FRAMES
import com.gymfiik.app.domain.model.PROFILE_TITLES
import com.gymfiik.app.domain.model.Sex
import com.gymfiik.app.domain.model.canShowTitle
import com.gymfiik.app.domain.model.isFrameUnlocked
import com.gymfiik.app.ui.components.GymFiikPrimaryButton
import com.gymfiik.app.ui.theme.AccentOptions
import com.gymfiik.app.ui.theme.ThemeMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenAutoBackup: () -> Unit,
    viewModel: ProfileViewModel = viewModel(factory = ProfileViewModel.Factory),
    updateViewModel: UpdateViewModel = viewModel(key = "update-settings", factory = UpdateViewModel.Factory),
) {
    val accentArgb by viewModel.currentAccentArgb.collectAsState(
        initialValue = AccentOptions.GRAFITE.argb,
    )
    val themeMode by viewModel.currentThemeMode.collectAsState(
        initialValue = ThemeMode.LIGHT,
    )
    val blockScreenCapture by viewModel.blockScreenCapture.collectAsState(initialValue = false)
    val blockOnLaunch by viewModel.blockOnLaunch.collectAsState(initialValue = false)
    val displayName by viewModel.displayName.collectAsState(initialValue = "")
    val age by viewModel.age.collectAsState(initialValue = null)
    val sex by viewModel.sex.collectAsState(initialValue = Sex.UNSPECIFIED)
    val weeklyGoal by viewModel.weeklyGoal.collectAsState(initialValue = 3)
    val appLanguage by viewModel.appLanguage.collectAsState(initialValue = com.gymfiik.app.ui.theme.AppLanguage.AUTO)
    val profileFrameTier by viewModel.profileFrameTier.collectAsState(initialValue = null)
    val profileTitle by viewModel.profileTitle.collectAsState(initialValue = null)
    val profileUiState by viewModel.state.collectAsState(initialValue = com.gymfiik.app.ui.screens.tabs.ProfileUiState())
    val rankingLevelIndex = profileUiState.ranking.current.index
    val updateChecksEnabled by updateViewModel.checksEnabled.collectAsState(initialValue = true)
    val updateChecksPerDay by updateViewModel.checksPerDay.collectAsState(initialValue = 4)
    val availableUpdate by updateViewModel.availableUpdate.collectAsState(initialValue = null)
    val lastUpdateCheckAt by updateViewModel.lastCheckAt.collectAsState(initialValue = 0L)
    val updateMessage by updateViewModel.manualMessage.collectAsState(initialValue = null)
    val accentColor = LocalAccentColor.current
    var showProfileDialog by remember { mutableStateOf(false) }
    var showVersionLog by remember { mutableStateOf(false) }
    var showAccentPicker by remember { mutableStateOf(false) }
    var showThemeModePicker by remember { mutableStateOf(false) }
    var showLanguagePicker by remember { mutableStateOf(false) }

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
                GymFiikPanelRow(onClick = { showLanguagePicker = true }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                androidx.compose.ui.res.stringResource(com.gymfiik.app.R.string.app_language),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                androidx.compose.ui.res.stringResource(com.gymfiik.app.R.string.app_language_note),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = appLanguage.nativeLabel,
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

            GymFiikSectionHeader(title = "Perfil")
            GymFiikPanel {
                GymFiikPanelRow(onClick = { showProfileDialog = true }) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Nome, idade e sexo", style = MaterialTheme.typography.titleMedium)
                        Text(
                            buildList {
                                if (displayName.isNotBlank()) add(displayName)
                                age?.let { add("$it anos") }
                                add(sex.label)
                            }.joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                            "Escolha uma pasta e o app salva seus dados sozinho na frequência escolhida.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            GymFiikSectionHeader(title = "Treino")
            GymFiikPanel {
                GymFiikPanelRow {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Meta semanal de treinos", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Quantas sessões concluídas completam a missão da semana.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(2, 3, 4, 5).forEach { option ->
                                FilterChip(
                                    selected = weeklyGoal == option,
                                    onClick = { viewModel.setWeeklyGoal(option) },
                                    label = { Text("$option×") },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }

            GymFiikSectionHeader(title = "Atualizações")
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
                            Text("Verificar atualizações", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Avisa dentro do app quando houver versão nova nas releases.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = updateChecksEnabled,
                            onCheckedChange = updateViewModel::setEnabled,
                        )
                    }
                }
                GymFiikPanelDivider()
                GymFiikPanelRow(
                    onClick = if (updateChecksEnabled) updateViewModel::checkNowManually else null,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Verificar agora", style = MaterialTheme.typography.titleMedium)
                        Text(
                            when {
                                !updateChecksEnabled -> "Ative a verificação para checar manualmente."
                                lastUpdateCheckAt > 0L -> "Última verificação: ${formatDateTime(lastUpdateCheckAt)}"
                                else -> "Nunca verificado neste aparelho."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                GymFiikPanelDivider()
                GymFiikPanelRow {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Verificações por dia", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "A verificação automática ao abrir o app respeita este ritmo.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            UPDATE_CHECKS_PER_DAY_OPTIONS.forEach { option ->
                                FilterChip(
                                    selected = updateChecksPerDay == option,
                                    onClick = { updateViewModel.setChecksPerDay(option) },
                                    enabled = updateChecksEnabled,
                                    label = { Text("$option×/dia") },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
                updateMessage?.let { message ->
                    GymFiikPanelDivider()
                    GymFiikPanelRow {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = updateViewModel::consumeManualMessage) { Text("OK") }
                        }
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
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = BuildConfig.VERSION_NAME,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            availableUpdate?.let { newer ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(accentColor),
                                    )
                                    Icon(
                                        Icons.Filled.Warning,
                                        contentDescription = "Nova versão disponível",
                                        tint = accentColor,
                                        modifier = Modifier.size(14.dp).padding(start = 2.dp),
                                    )
                                    Text(
                                        text = "Nova versão ${newer.versionName} disponível",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accentColor,
                                        modifier = Modifier.padding(start = 2.dp),
                                    )
                                }
                            }
                        }
                    }
                }
                GymFiikPanelDivider()
                GymFiikPanelRow(onClick = { showVersionLog = true }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Log de versões", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Novidades e correções de cada atualização.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            painter = androidx.compose.ui.res.painterResource(
                                com.gymfiik.app.R.drawable.ms_history,
                            ),
                            contentDescription = "Abrir log de versões",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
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

    if (showLanguagePicker) {
        AppLanguageSheet(
            current = appLanguage,
            onPick = { language ->
                viewModel.setAppLanguage(language)
                showLanguagePicker = false
            },
            onDismiss = { showLanguagePicker = false },
        )
    }

    if (showAccentPicker) {
        AccentPickerSheet(
            currentArgb = accentArgb,
            rankingLevelIndex = rankingLevelIndex,
            onPick = { argb ->
                viewModel.setAccent(argb)
                showAccentPicker = false
            },
            onDismiss = { showAccentPicker = false },
        )
    }

    if (showVersionLog) {
        VersionChangelogDialog(
            currentVersion = BuildConfig.VERSION_NAME,
            onDismiss = { showVersionLog = false },
        )
    }

    if (showProfileDialog) {
        ProfileInfoDialog(
            initialName = displayName,
            initialAge = age,
            initialSex = sex,
            initialFrameTier = profileFrameTier,
            initialTitle = profileTitle,
            levelIndex = rankingLevelIndex,
            onDismiss = { showProfileDialog = false },
            onSave = { name, ageValue, sexValue, frameTier, titleId ->
                viewModel.setDisplayName(name)
                viewModel.setAge(ageValue)
                viewModel.setSex(sexValue)
                viewModel.setProfileFrameTier(frameTier)
                viewModel.setProfileTitle(titleId)
                showProfileDialog = false
            },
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

@Composable
private fun ProfileInfoDialog(
    initialName: String,
    initialAge: Int?,
    initialSex: Sex,
    initialFrameTier: Int?,
    initialTitle: String?,
    levelIndex: Int,
    onDismiss: () -> Unit,
    onSave: (String, Int?, Sex, Int?, String?) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var ageText by remember { mutableStateOf(initialAge?.toString() ?: "") }
    var sex by remember { mutableStateOf(initialSex) }
    var frameTier by remember { mutableStateOf(initialFrameTier) }
    var titleId by remember { mutableStateOf(initialTitle) }

    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Perfil") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nome") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = ageText, onValueChange = { ageText = it.filter(Char::isDigit).take(3) }, label = { Text("Idade") },
                    singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Sex.entries.forEach { option ->
                        val selected = option == sex
                        androidx.compose.material3.FilterChip(selected = selected, onClick = { sex = option }, label = { Text(option.label) })
                    }
                }
                Text("Moldura do perfil", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    androidx.compose.material3.FilterChip(
                        selected = frameTier == null,
                        onClick = { frameTier = null },
                        label = { Text("Sem moldura") },
                        modifier = Modifier.weight(1f),
                    )
                    PROFILE_FRAMES.forEach { frame ->
                        val unlocked = isFrameUnlocked(frame, levelIndex)
                        androidx.compose.material3.FilterChip(
                            selected = frameTier == frame.tierIndex,
                            onClick = { if (unlocked) frameTier = frame.tierIndex },
                            enabled = unlocked,
                            label = { Text(if (unlocked) frame.name.removePrefix("Moldura ") else "🔒 ${frame.name.removePrefix("Moldura ")}") },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Text("Título do perfil", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PROFILE_TITLES.forEach { title ->
                        val unlocked = canShowTitle(title, levelIndex)
                        androidx.compose.material3.FilterChip(
                            selected = titleId == title.id,
                            onClick = { if (unlocked) titleId = if (titleId == title.id) null else title.id },
                            enabled = unlocked,
                            label = { Text(if (unlocked) title.label else "🔒 ${title.label}") },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(name.trim(), ageText.trim().toIntOrNull(), sex, frameTier, titleId) }) { Text("Salvar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
