package com.gymfiik.app.ui.onboarding

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gymfiik.app.BuildConfig
import com.gymfiik.app.R
import com.gymfiik.app.domain.model.Sex
import com.gymfiik.app.media.ProfileImageKind
import com.gymfiik.app.repository.SettingsRepository
import com.gymfiik.app.ui.components.ExercisePhoto
import com.gymfiik.app.ui.screens.profile.ProfileMediaViewModel
import com.gymfiik.app.ui.theme.AccentOptions
import com.gymfiik.app.ui.theme.LocalAccentColor
import com.gymfiik.app.ui.theme.ThemeMode
import com.gymfiik.app.ui.util.accentOptionLabel
import com.gymfiik.app.ui.util.themeModeLabel
import kotlinx.coroutines.launch

private enum class OnboardingStep(
    @androidx.annotation.StringRes val titleRes: Int,
    @androidx.annotation.StringRes val subtitleRes: Int,
) {
    WELCOME(R.string.onboarding_welcome, R.string.onboarding_welcome_sub),
    LANGUAGE(R.string.onboarding_language_title, R.string.onboarding_language_subtitle),
    NAME(R.string.onboarding_name_title, R.string.onboarding_name_sub),
    AGE(R.string.onboarding_age_title, R.string.onboarding_age_sub),
    SEX(R.string.onboarding_sex_title, R.string.onboarding_sex_sub),
    TRAINING_DAYS(R.string.onboarding_training_days_title, R.string.onboarding_training_days_sub),
    PHOTO(R.string.onboarding_photo_title, R.string.onboarding_photo_sub),
    BANNER(R.string.onboarding_banner_title, R.string.onboarding_banner_sub),
    THEME(R.string.onboarding_theme_title, R.string.onboarding_theme_sub),
    ACCENT(R.string.onboarding_accent_title, R.string.onboarding_accent_sub),
    DONE(R.string.onboarding_done_title, R.string.onboarding_done_sub),
}

/** Configuração inicial animada; ao final, salva o que foi escolhido. */
@Composable
fun OnboardingScreen(
    repository: SettingsRepository,
    onLanguageChange: (com.gymfiik.app.ui.theme.AppLanguage) -> Unit = {},
    viewModel: ProfileMediaViewModel = viewModel(factory = ProfileMediaViewModel.Factory),
) {
    val accent = LocalAccentColor.current
    val scope = rememberCoroutineScope()

    var stepIndex by remember { mutableIntStateOf(0) }
    var name by remember { mutableStateOf("") }
    var ageText by remember { mutableStateOf("") }
    var sex by remember { mutableStateOf(Sex.UNSPECIFIED) }
    val appLanguageState by repository.appLanguage.collectAsStateWithLifecycle(
        initialValue = com.gymfiik.app.ui.theme.AppLanguage.AUTO,
    )

    val accentArgb by repository.accentArgb.collectAsStateWithLifecycle(initialValue = AccentOptions.GRAFITE.argb)
    val themeMode by repository.themeMode.collectAsStateWithLifecycle(initialValue = ThemeMode.LIGHT)
    val trainingMask by repository.trainingWeekdaysMask.collectAsStateWithLifecycle(initialValue = 0)
    val media by viewModel.state.collectAsStateWithLifecycle()

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { viewModel.select(it, ProfileImageKind.PHOTO) }
    }
    val bannerPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { viewModel.select(it, ProfileImageKind.BANNER) }
    }

    val steps = OnboardingStep.entries
    val step = steps[stepIndex]
    val isLast = stepIndex == steps.lastIndex
    val infinite = rememberInfiniteTransition(label = "onb")
    val reduceMotion = com.gymfiik.app.ui.components.rememberReduceMotion()
    val pulse by infinite.animateFloat(
        initialValue = 1f,
        targetValue = if (reduceMotion) 1f else 1.06f,
        animationSpec = infiniteRepeatable(tween(if (reduceMotion) 1 else 1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse",
    )
    val animatedAccent by animateColorAsState(accent, label = "accent")

    fun finish() {
        val finalName = name.trim()
        val finalAge = ageText.trim().toIntOrNull()
        val finalSex = sex
        // `NonCancellable`: ao concluir, o `OnboardingGate` remove esta tela
        // e cancela o `scope`; o salvamento não pode ser perdido no meio.
        scope.launch(kotlinx.coroutines.NonCancellable) {
            repository.setDisplayName(finalName)
            repository.setAge(finalAge)
            repository.setSex(finalSex)
            repository.setOnboardingCompletedVersion(BuildConfig.VERSION_CODE)
            // Uma vez só: nenhuma atualização reabre esta tela.
            repository.setOnboardingCompleted(true)
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // Fundo animado sutil.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(animatedAccent.copy(alpha = 0.10f), Color.Transparent, animatedAccent.copy(alpha = 0.06f)),
                    ),
                ),
        )

        Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
            // Progresso animado.
            Row(verticalAlignment = Alignment.CenterVertically) {
                steps.forEachIndexed { i, _ ->
                    val w by animateFloatAsState(if (i <= stepIndex) 1f else 0f, spring(stiffness = Spring.StiffnessLow), label = "dot")
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 2.dp)
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(
                                if (i <= stepIndex) animatedAccent.copy(alpha = 0.4f + 0.6f * w)
                                else MaterialTheme.colorScheme.surfaceVariant,
                            ),
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
            TextButton(onClick = { stepIndex = steps.lastIndex; finish() }) { Text(stringResource(R.string.onboarding_skip)) }
            Spacer(Modifier.height(8.dp))

            Box(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()), contentAlignment = Alignment.Center) {
                AnimatedContent(
                    targetState = stepIndex,
                    transitionSpec = {
                        (slideInHorizontally { it / 3 } + fadeIn(tween(300))) togetherWith
                            (slideOutHorizontally { -it / 3 } + fadeOut(tween(200)))
                    },
                    label = "step",
                ) { index ->
                    val s = steps[index]
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        OnboardingHeader(s, pulse, animatedAccent)
                        when (s) {
                            OnboardingStep.WELCOME, OnboardingStep.DONE -> Unit
                            OnboardingStep.LANGUAGE -> LanguageStep(
                                current = appLanguageState,
                                onPick = { picked ->
                                    scope.launch { repository.setAppLanguage(picked) }
                                    // Recarga com aviso: a escolha já foi
                                    // salva; o app precisa reiniciar para os
                                    // recursos nativos entrarem no novo locale.
                                    onLanguageChange(picked)
                                },
                            )
                            OnboardingStep.NAME -> OutlinedTextField(
                                value = name, onValueChange = { name = it }, singleLine = true,
                                label = { Text(stringResource(R.string.onboarding_name)) }, modifier = Modifier.fillMaxWidth(),
                            )
                            OnboardingStep.AGE -> OutlinedTextField(
                                value = ageText, onValueChange = { ageText = it.filter(Char::isDigit).take(3) }, singleLine = true,
                                label = { Text(stringResource(R.string.onboarding_age)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OnboardingStep.SEX -> SexPicker(sex) { sex = it }
                            OnboardingStep.TRAINING_DAYS -> TrainingDaysCountPicker(
                                selectedCount = com.gymfiik.app.domain.model.TrainingWeekdays.countOf(trainingMask),
                            ) { count ->
                                scope.launch {
                                    repository.setTrainingWeekdaysMask(
                                        com.gymfiik.app.domain.model.TrainingWeekdays.suggestedMask(count),
                                    )
                                }
                            }
                            OnboardingStep.PHOTO -> ImagePick(
                                label = stringResource(R.string.onboarding_add_photo), icon = Icons.Filled.Person,
                                imagePath = media.selectedPhotoPath, kind = ProfileImageKind.PHOTO,
                                fallbackLabel = stringResource(R.string.common_photo_fallback),
                                onPick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            )
                            OnboardingStep.BANNER -> ImagePick(
                                label = stringResource(R.string.onboarding_add_banner), icon = Icons.Filled.Add,
                                imagePath = media.selectedBannerPath, kind = ProfileImageKind.BANNER,
                                fallbackLabel = stringResource(R.string.common_banner_fallback),
                                onPick = { bannerPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            )
                            OnboardingStep.THEME -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                ThemeMode.entries.forEach { mode ->
                                    ChoiceChip(themeModeLabel(mode), mode == themeMode, animatedAccent) {
                                        scope.launch { repository.setThemeMode(mode) }
                                    }
                                }
                            }
                            OnboardingStep.ACCENT -> AccentGrid(accentArgb, animatedAccent) { argb ->
                                scope.launch { repository.setAccentArgb(argb) }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = true) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = { if (stepIndex > 0) stepIndex-- }, enabled = stepIndex > 0) { Text(stringResource(R.string.onboarding_back)) }
                    Button(
                        onClick = { if (isLast) finish() else stepIndex++ },
                        modifier = Modifier.scale(if (isLast) pulse else 1f),
                    ) { Text(if (isLast) stringResource(R.string.onboarding_start) else stringResource(R.string.onboarding_continue)) }
                }
            }
        }
    }
}

@Composable
private fun OnboardingHeader(step: OnboardingStep, pulse: Float, accent: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .size(88.dp)
                .scale(pulse)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            when (step) {
                OnboardingStep.SEX -> Unit
                else -> Icon(
                    if (step == OnboardingStep.WELCOME || step == OnboardingStep.DONE) Icons.Filled.Add else Icons.Filled.Person,
                    contentDescription = null, tint = accent, modifier = Modifier.size(44.dp),
                )
            }
        }
        Text(stringResource(step.titleRes), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Text(stringResource(step.subtitleRes), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

@Composable
private fun SexPicker(selected: Sex, onPick: (Sex) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        SexCard(stringResource(R.string.sex_male), Icons.Filled.Person, selected == Sex.HOMEM, Modifier.weight(1f)) { onPick(Sex.HOMEM) }
        SexCard(stringResource(R.string.sex_female), Icons.Filled.Person, selected == Sex.MULHER, Modifier.weight(1f)) { onPick(Sex.MULHER) }
    }
    TextButton(onClick = { onPick(Sex.UNSPECIFIED) }) { Text(stringResource(R.string.onboarding_skip)) }
}

@Composable
private fun SexCard(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, selected: Boolean, modifier: Modifier, onPick: () -> Unit) {
    val accent = LocalAccentColor.current
    Surface(
        modifier = modifier.clickable(onClick = onPick).border(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant,
            shape = RoundedCornerShape(16.dp),
        ),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) accent.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, contentDescription = label, tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(36.dp))
            Text(label, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun ChoiceChip(label: String, selected: Boolean, accent: Color, onPick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onPick).border(
            if (selected) 2.dp else 1.dp, if (selected) accent else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp),
        ),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) accent.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant,
    ) { Text(label, Modifier.fillMaxWidth().padding(14.dp), textAlign = TextAlign.Center) }
}

@Composable
private fun AccentGrid(currentArgb: Int, accent: Color, onPick: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AccentOptions.entries.forEach { opt ->
            val selected = opt.argb == currentArgb
            Surface(
                modifier = Modifier.fillMaxWidth().clickable { onPick(opt.argb) }.border(
                    if (selected) 2.dp else 1.dp, if (selected) accent else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp),
                ),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
            ) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(26.dp).clip(CircleShape).background(opt.color))
                    Text(accentOptionLabel(opt), Modifier.weight(1f))
                    if (selected) Icon(Icons.Filled.Add, contentDescription = null, tint = accent)
                }
            }
        }
    }
}

@Composable
private fun ImagePick(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, imagePath: String?, kind: ProfileImageKind, fallbackLabel: String, onPick: () -> Unit) {
    val isBanner = kind == ProfileImageKind.BANNER
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ExercisePhoto(
            photoPath = imagePath,
            fallbackLabel = fallbackLabel,
            contentDescription = null,
            shape = RoundedCornerShape(if (isBanner) 14.dp else 100.dp),
            maxDecodeDimension = kind.maxDimension,
            modifier = Modifier
                .width(if (isBanner) 240.dp else 120.dp)
                .height(if (isBanner) 110.dp else 120.dp),
        )
        Button(onClick = onPick) { Icon(icon, contentDescription = null); Spacer(Modifier.width(6.dp)); Text(label) }
    }
}

@Composable
private fun LanguageStep(
    current: com.gymfiik.app.ui.theme.AppLanguage,
    onPick: (com.gymfiik.app.ui.theme.AppLanguage) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        com.gymfiik.app.ui.theme.AppLanguage.entries.forEach { language ->
            val selected = language == current
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onPick(language) }
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                androidx.compose.material3.RadioButton(
                    selected = selected,
                    onClick = { onPick(language) },
                )
                Text(
                    text = when (language) {
                        com.gymfiik.app.ui.theme.AppLanguage.AUTO ->
                            stringResourceCompat(R.string.app_language_auto)
                        com.gymfiik.app.ui.theme.AppLanguage.ENGLISH ->
                            stringResourceCompat(R.string.language_english)
                        com.gymfiik.app.ui.theme.AppLanguage.PORTUGUESE ->
                            stringResourceCompat(R.string.language_portuguese)
                        com.gymfiik.app.ui.theme.AppLanguage.SPANISH ->
                            stringResourceCompat(R.string.language_spanish)
                        com.gymfiik.app.ui.theme.AppLanguage.FRENCH ->
                            stringResourceCompat(R.string.language_french)
                        com.gymfiik.app.ui.theme.AppLanguage.GERMAN ->
                            stringResourceCompat(R.string.language_german)
                        com.gymfiik.app.ui.theme.AppLanguage.ITALIAN ->
                            stringResourceCompat(R.string.language_italian)
                        com.gymfiik.app.ui.theme.AppLanguage.JAPANESE ->
                            stringResourceCompat(R.string.language_japanese)
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                )
            }
        }
    }
}

@Composable
private fun stringResourceCompat(@androidx.annotation.StringRes id: Int): String =
    androidx.compose.ui.res.stringResource(id)
