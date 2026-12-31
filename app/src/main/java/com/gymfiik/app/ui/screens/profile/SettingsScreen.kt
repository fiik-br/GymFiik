package com.gymfiik.app.ui.screens.profile

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle as collectAsState
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gymfiik.app.BuildConfig
import com.gymfiik.app.R
import com.gymfiik.app.ui.components.GitHubLink
import com.gymfiik.app.ui.components.GymFiikPanel
import com.gymfiik.app.ui.components.GymFiikPanelDivider
import com.gymfiik.app.ui.components.GymFiikPanelRow
import com.gymfiik.app.ui.components.GymFiikSectionHeader
import com.gymfiik.app.ui.components.formatDateTime
import com.gymfiik.app.ui.theme.LocalAccentColor
import com.gymfiik.app.ui.theme.LocalAppLocale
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
import com.gymfiik.app.ui.util.accentOptionLabel
import com.gymfiik.app.ui.util.profileFrameTierLabel
import com.gymfiik.app.ui.util.profileTitleLabel
import com.gymfiik.app.ui.util.sexLabel
import com.gymfiik.app.ui.util.themeModeLabel

private enum class ReminderToggle { WORKOUT, BACKUP }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenAutoBackup: () -> Unit,
    onLanguageChange: (com.gymfiik.app.ui.theme.AppLanguage) -> Unit = {},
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
    val workoutRemindersEnabled by viewModel.workoutRemindersEnabled.collectAsState(initialValue = false)
    val backupReminderEnabled by viewModel.backupReminderEnabled.collectAsState(initialValue = false)
    val displayName by viewModel.displayName.collectAsState(initialValue = "")
    val age by viewModel.age.collectAsState(initialValue = null)
    val sex by viewModel.sex.collectAsState(initialValue = Sex.UNSPECIFIED)
    val weeklyGoal by viewModel.weeklyGoal.collectAsState(initialValue = 3)
    val warmupSetsCountForRanking by viewModel.warmupSetsCountForRanking.collectAsState(initialValue = false)
    val appLanguage by viewModel.appLanguage.collectAsState(initialValue = com.gymfiik.app.ui.theme.AppLanguage.AUTO)
    val profileFrameTier by viewModel.profileFrameTier.collectAsState(initialValue = null)
    val profileTitle by viewModel.profileTitle.collectAsState(initialValue = null)
    val profileUiState by viewModel.state.collectAsState(initialValue = com.gymfiik.app.ui.screens.tabs.ProfileUiState())
    val rankingLevelIndex = profileUiState.ranking.current.index
    val updateChecksEnabled by updateViewModel.checksEnabled.collectAsState(initialValue = true)
    val availableUpdate by updateViewModel.availableUpdate.collectAsState(initialValue = null)
    val lastUpdateCheckAt by updateViewModel.lastCheckAt.collectAsState(initialValue = 0L)
    val updateMessage by updateViewModel.manualMessage.collectAsState(initialValue = null)
    val personalChallenges by viewModel.challenges.collectAsState()
    val activeChallenges = personalChallenges.filter {
        it.challenge.isActiveOn(java.time.LocalDate.now())
    }
    val trainingDaysMask by viewModel.trainingDaysMask.collectAsState(initialValue = 0)
    val dayLocale = LocalAppLocale.current
    var showChallengeManager by remember { mutableStateOf(false) }
    val accentColor = LocalAccentColor.current
    var showProfileDialog by remember { mutableStateOf(false) }
    var showVersionLog by remember { mutableStateOf(false) }
    var showTerms by remember { mutableStateOf(false) }
    var showPrivacyPolicy by remember { mutableStateOf(false) }
    var showAccentPicker by remember { mutableStateOf(false) }
    var showThemeModePicker by remember { mutableStateOf(false) }
    var showLanguagePicker by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val permissionNeededMessage = stringResource(R.string.settings_notification_permission_needed)
    var pendingReminderToggle by remember { mutableStateOf<ReminderToggle?>(null) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val kind = pendingReminderToggle
        pendingReminderToggle = null
        if (granted) {
            when (kind) {
                ReminderToggle.WORKOUT -> viewModel.setWorkoutRemindersEnabled(true)
                ReminderToggle.BACKUP -> viewModel.setBackupReminderEnabled(true)
                null -> Unit
            }
        } else {
            Toast.makeText(context, permissionNeededMessage, Toast.LENGTH_LONG).show()
        }
    }
    fun toggleReminder(kind: ReminderToggle, enabled: Boolean) {
        if (!enabled) {
            when (kind) {
                ReminderToggle.WORKOUT -> viewModel.setWorkoutRemindersEnabled(false)
                ReminderToggle.BACKUP -> viewModel.setBackupReminderEnabled(false)
            }
            return
        }
        val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            pendingReminderToggle = kind
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            when (kind) {
                ReminderToggle.WORKOUT -> viewModel.setWorkoutRemindersEnabled(true)
                ReminderToggle.BACKUP -> viewModel.setBackupReminderEnabled(true)
            }
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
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
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            GymFiikSectionHeader(title = stringResource(R.string.settings_appearance))
            GymFiikPanel {
                GymFiikPanelRow(onClick = { showThemeModePicker = true }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(stringResource(R.string.settings_theme), style = MaterialTheme.typography.titleMedium)
                            Text(
                                stringResource(R.string.settings_theme_system),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = themeModeLabel(themeMode),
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
                            Text(stringResource(R.string.settings_app_color), style = MaterialTheme.typography.titleMedium)
                            Text(
                                stringResource(R.string.settings_change_default_color),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = accentOptionLabel(AccentOptions.resolve(accentArgb)),
                            style = MaterialTheme.typography.labelLarge,
                            color = AccentOptions.resolve(accentArgb).color,
                        )
                    }
                }
            }

            GymFiikSectionHeader(title = stringResource(R.string.settings_profile))
            GymFiikPanel {
                GymFiikPanelRow(onClick = { showProfileDialog = true }) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(R.string.settings_name_age_sex), style = MaterialTheme.typography.titleMedium)
                        Text(
                            buildList {
                                if (displayName.isNotBlank()) add(displayName)
                                age?.let { add(stringResource(R.string.settings_years_old, it)) }
                                add(sexLabel(sex))
                            }.joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            GymFiikSectionHeader(title = stringResource(R.string.settings_privacy))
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
                            Text(stringResource(R.string.settings_block_screenshot), style = MaterialTheme.typography.titleMedium)
                            Text(
                                stringResource(R.string.settings_block_screenshot_hint),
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
                            Text(stringResource(R.string.settings_block_app_entry), style = MaterialTheme.typography.titleMedium)
                            Text(
                                stringResource(R.string.settings_block_app_entry_hint),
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

            GymFiikSectionHeader(title = stringResource(R.string.settings_data))
            GymFiikPanel {
                GymFiikPanelRow(onClick = onOpenBackup) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(R.string.settings_backup_restore), style = MaterialTheme.typography.titleMedium)
                        Text(
                            stringResource(R.string.settings_backup_restore_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                GymFiikPanelDivider()
                GymFiikPanelRow(onClick = onOpenAutoBackup) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(R.string.settings_auto_backup_drive), style = MaterialTheme.typography.titleMedium)
                        Text(
                            stringResource(R.string.settings_auto_backup_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            GymFiikSectionHeader(title = stringResource(R.string.settings_reminders))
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
                            Text(stringResource(R.string.settings_workout_reminders), style = MaterialTheme.typography.titleMedium)
                            Text(
                                stringResource(R.string.settings_workout_reminders_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = workoutRemindersEnabled,
                            onCheckedChange = { toggleReminder(ReminderToggle.WORKOUT, it) },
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
                            Text(stringResource(R.string.settings_backup_reminder), style = MaterialTheme.typography.titleMedium)
                            Text(
                                stringResource(R.string.settings_backup_reminder_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = backupReminderEnabled,
                            onCheckedChange = { toggleReminder(ReminderToggle.BACKUP, it) },
                        )
                    }
                }
            }

            GymFiikSectionHeader(title = stringResource(R.string.settings_training))
            GymFiikPanel {
                GymFiikPanelRow {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.settings_weekly_goal), style = MaterialTheme.typography.titleMedium)
                        Text(
                            stringResource(R.string.settings_weekly_goal_hint),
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
                GymFiikPanelDivider()
                GymFiikPanelRow {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.settings_training_days), style = MaterialTheme.typography.titleMedium)
                        Text(
                            stringResource(R.string.settings_training_days_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            java.time.DayOfWeek.entries.forEach { day ->
                                FilterChip(
                                    selected = com.gymfiik.app.domain.model.TrainingWeekdays.daysOf(trainingDaysMask).contains(day),
                                    onClick = { viewModel.toggleTrainingDay(day) },
                                    label = { Text(day.getDisplayName(java.time.format.TextStyle.SHORT, dayLocale)) },
                                )
                            }
                        }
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
                            Text(stringResource(R.string.settings_warmup_ranking), style = MaterialTheme.typography.titleMedium)
                            Text(
                                stringResource(R.string.settings_warmup_ranking_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = warmupSetsCountForRanking,
                            onCheckedChange = viewModel::setWarmupSetsCountForRanking,
                        )
                    }
                }
                if (activeChallenges.isNotEmpty()) {
                    GymFiikPanelDivider()
                    GymFiikPanelRow(onClick = { showChallengeManager = true }) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(stringResource(R.string.profile_personal_challenges), style = MaterialTheme.typography.titleMedium)
                            Text(
                                stringResource(R.string.settings_personal_challenges_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            if (showChallengeManager) {
                androidx.compose.material3.AlertDialog(
                    onDismissRequest = { showChallengeManager = false },
                    title = { Text(stringResource(R.string.profile_personal_challenges)) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            activeChallenges.forEach { progress ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(progress.challenge.title, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "${progress.percent}%",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    TextButton(onClick = { viewModel.deleteChallenge(progress.challenge.id) }) {
                                        Text(stringResource(R.string.common_delete), color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            viewModel.deleteAllChallenges()
                            showChallengeManager = false
                        }) {
                            Text(
                                stringResource(R.string.settings_delete_all_challenges),
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showChallengeManager = false }) {
                            Text(stringResource(R.string.common_cancel))
                        }
                    },
                )
            }

            GymFiikSectionHeader(title = stringResource(R.string.settings_updates))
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
                            Text(stringResource(R.string.settings_check_updates), style = MaterialTheme.typography.titleMedium)
                            Text(
                                stringResource(R.string.settings_check_updates_hint),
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
                        Text(stringResource(R.string.settings_check_now), style = MaterialTheme.typography.titleMedium)
                        Text(
                            when {
                                !updateChecksEnabled -> stringResource(R.string.settings_checks_disabled)
                                lastUpdateCheckAt > 0L -> stringResource(R.string.settings_last_check, formatDateTime(lastUpdateCheckAt, locale = LocalAppLocale.current))
                                else -> stringResource(R.string.settings_never_checked)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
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
                            TextButton(onClick = updateViewModel::consumeManualMessage) { Text(stringResource(R.string.common_ok)) }
                        }
                    }
                }
            }

            GymFiikSectionHeader(title = stringResource(R.string.settings_about))
            GymFiikPanel {
                GymFiikPanelRow {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(stringResource(R.string.settings_version), style = MaterialTheme.typography.titleMedium)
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
                                        contentDescription = stringResource(R.string.settings_update_available_cd),
                                        tint = accentColor,
                                        modifier = Modifier.size(14.dp).padding(start = 2.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.settings_new_version_available, newer.versionName),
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
                            Text(stringResource(R.string.settings_version_log), style = MaterialTheme.typography.titleMedium)
                            Text(
                                stringResource(R.string.settings_version_log_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            painter = androidx.compose.ui.res.painterResource(
                                com.gymfiik.app.R.drawable.ms_history,
                            ),
                            contentDescription = stringResource(R.string.settings_open_version_log_cd),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                GymFiikPanelDivider()
                GymFiikPanelRow(onClick = { showTerms = true }) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(R.string.settings_terms), style = MaterialTheme.typography.titleMedium)
                        Text(
                            stringResource(R.string.settings_terms_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                GymFiikPanelDivider()
                GymFiikPanelRow(onClick = { showPrivacyPolicy = true }) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(R.string.settings_privacy_policy), style = MaterialTheme.typography.titleMedium)
                        Text(
                            stringResource(R.string.settings_privacy_policy_hint),
                            style = MaterialTheme.typography.bodySmall,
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

    if (showTerms) {
        LegalTextDialog(
            title = stringResource(R.string.settings_terms),
            body = stringResource(R.string.legal_terms_body),
            onDismiss = { showTerms = false },
        )
    }

    if (showPrivacyPolicy) {
        LegalTextDialog(
            title = stringResource(R.string.settings_privacy_policy),
            body = stringResource(R.string.legal_privacy_body),
            onDismiss = { showPrivacyPolicy = false },
        )
    }

    if (showLanguagePicker) {
        AppLanguageSheet(
            current = appLanguage,
            onPick = { language ->
                viewModel.setAppLanguage(language)
                showLanguagePicker = false
                // Trocar de idioma exige recarregar o app para os
                // recursos nativos (pickers, system bars) entrarem no
                // novo locale; o aviso vem da MainActivity.
                onLanguageChange(language)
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
private fun LegalTextDialog(
    title: String,
    body: String,
    onDismiss: () -> Unit,
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(body, style = MaterialTheme.typography.bodyMedium)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.common_close))
            }
        },
    )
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
        title = { Text(stringResource(R.string.settings_profile)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(stringResource(R.string.common_name)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = ageText, onValueChange = { ageText = it.filter(Char::isDigit).take(3) }, label = { Text(stringResource(R.string.onboarding_age)) },
                    singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth(),
                )
                // Chips com largura natural em FlowRow: nomes e molduras
                // ficam numa linha só, sem texto espremido na vertical.
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Sex.entries.forEach { option ->
                        val selected = option == sex
                        androidx.compose.material3.FilterChip(selected = selected, onClick = { sex = option }, label = { Text(sexLabel(option)) })
                    }
                }
                Text(stringResource(R.string.profile_frame_title), style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    androidx.compose.material3.FilterChip(
                        selected = frameTier == null,
                        onClick = { frameTier = null },
                        label = { Text(stringResource(R.string.profile_no_frame)) },
                    )
                    PROFILE_FRAMES.forEach { frame ->
                        val unlocked = isFrameUnlocked(frame, levelIndex)
                        androidx.compose.material3.FilterChip(
                            selected = frameTier == frame.tierIndex,
                            onClick = { if (unlocked) frameTier = frame.tierIndex },
                            enabled = unlocked,
                            label = {
                                val tierName = profileFrameTierLabel(frame)
                                Text(
                                    if (unlocked) tierName
                                    else stringResource(R.string.profile_locked_label, tierName),
                                )
                            },
                        )
                    }
                }
                Text(stringResource(R.string.profile_title_field), style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PROFILE_TITLES.forEach { title ->
                        val unlocked = canShowTitle(title, levelIndex)
                        androidx.compose.material3.FilterChip(
                            selected = titleId == title.id,
                            onClick = { if (unlocked) titleId = if (titleId == title.id) null else title.id },
                            enabled = unlocked,
                            label = {
                                val titleName = profileTitleLabel(title)
                                Text(
                                    if (unlocked) titleName
                                    else stringResource(R.string.profile_locked_label, titleName),
                                )
                            },
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(name.trim(), ageText.trim().toIntOrNull(), sex, frameTier, titleId) }) { Text(stringResource(R.string.common_save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) } },
    )
}
