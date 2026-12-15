package com.gymfiik.app.ui.screens.body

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
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.gymfiik.app.ui.theme.LocalAppLocale
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle as collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gymfiik.app.R
import com.gymfiik.app.ui.components.GymFiikPrimaryButton
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * Material3 date pickers exchange dates as UTC epoch milliseconds;
 * converting through UTC keeps the calendar day from drifting with
 * the device zone/DST.
 */
internal fun localDateToPickerMillis(date: LocalDate): Long =
    date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

internal fun pickerMillisToLocalDate(millis: Long): LocalDate =
    Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()

/**
 * Registers a new body metric entry (append-only: there is no edit).
 * The date is mandatory and always set — it starts on today and can
 * only be changed through the picker — while every physical field is
 * individually optional (spec: "além da data, pelo menos um campo
 * físico deve ser preenchido"). "Salvar" reports a violation instead
 * of failing silently, and every error keeps what the user typed.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BodyMetricFormScreen(
    onNavigateBack: () -> Unit,
    viewModel: BodyMetricsViewModel = viewModel(factory = BodyMetricsViewModel.Factory),
) {
    val state by viewModel.formState.collectAsState()
    var showDatePicker by remember { mutableStateOf(false) }
    val errorStrings = BodyMetricErrorStrings(
        fieldLabels = mapOf(
            BodyMetricField.WEIGHT_KG to stringResource(R.string.metrics_field_weight_kg),
            BodyMetricField.BODY_FAT_PERCENT to stringResource(R.string.metrics_field_body_fat_percent),
            BodyMetricField.CHEST_CM to stringResource(R.string.metrics_field_chest_cm),
            BodyMetricField.WAIST_CM to stringResource(R.string.metrics_field_waist_cm),
            BodyMetricField.HIP_CM to stringResource(R.string.metrics_field_hip_cm),
            BodyMetricField.LEFT_ARM_CM to stringResource(R.string.metrics_field_left_arm_cm),
            BodyMetricField.RIGHT_ARM_CM to stringResource(R.string.metrics_field_right_arm_cm),
            BodyMetricField.LEFT_THIGH_CM to stringResource(R.string.metrics_field_left_thigh_cm),
            BodyMetricField.RIGHT_THIGH_CM to stringResource(R.string.metrics_field_right_thigh_cm),
            BodyMetricField.NOTES to stringResource(R.string.exercise_notes),
        ),
        mustBeNumber = stringResource(R.string.metrics_error_must_be_number),
        mustBeFinite = stringResource(R.string.metrics_error_must_be_finite),
        mustBePositive = stringResource(R.string.metrics_error_must_be_positive),
        mustBeAtMost = stringResource(R.string.metrics_error_must_be_at_most),
        atLeastOne = stringResource(R.string.metrics_error_at_least_one),
        invalidEntry = stringResource(R.string.metrics_error_invalid_entry),
        saveFailed = stringResource(R.string.metrics_error_save_failed),
    )

    // A completed save pops the form; the list updates reactively.
    LaunchedEffect(state.saved) {
        if (state.saved) onNavigateBack()
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.metrics_new_measurement)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.common_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.metrics_fill_hint2),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = formatBodyMetricDate(state.date, LocalAppLocale.current),
                onValueChange = {},
                readOnly = true,
                label = { Text(stringResource(R.string.metrics_date_required)) },
                singleLine = true,
                trailingIcon = {
                    IconButton(onClick = { showDatePicker = true }) {
                        Icon(Icons.Filled.DateRange, contentDescription = stringResource(R.string.metrics_choose_date))
                    }
                },
                enabled = !state.saving,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricTextField(
                    value = state.draft.weightKg,
                    field = BodyMetricField.WEIGHT_KG,
                    onValueChange = viewModel::updateField,
                    modifier = Modifier.weight(1f),
                    enabled = !state.saving,
                )
                MetricTextField(
                    value = state.draft.bodyFatPercent,
                    field = BodyMetricField.BODY_FAT_PERCENT,
                    onValueChange = viewModel::updateField,
                    modifier = Modifier.weight(1f),
                    enabled = !state.saving,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricTextField(
                    value = state.draft.chestCm,
                    field = BodyMetricField.CHEST_CM,
                    onValueChange = viewModel::updateField,
                    modifier = Modifier.weight(1f),
                    enabled = !state.saving,
                )
                MetricTextField(
                    value = state.draft.waistCm,
                    field = BodyMetricField.WAIST_CM,
                    onValueChange = viewModel::updateField,
                    modifier = Modifier.weight(1f),
                    enabled = !state.saving,
                )
                MetricTextField(
                    value = state.draft.hipCm,
                    field = BodyMetricField.HIP_CM,
                    onValueChange = viewModel::updateField,
                    modifier = Modifier.weight(1f),
                    enabled = !state.saving,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricTextField(
                    value = state.draft.leftArmCm,
                    field = BodyMetricField.LEFT_ARM_CM,
                    onValueChange = viewModel::updateField,
                    modifier = Modifier.weight(1f),
                    enabled = !state.saving,
                )
                MetricTextField(
                    value = state.draft.rightArmCm,
                    field = BodyMetricField.RIGHT_ARM_CM,
                    onValueChange = viewModel::updateField,
                    modifier = Modifier.weight(1f),
                    enabled = !state.saving,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricTextField(
                    value = state.draft.leftThighCm,
                    field = BodyMetricField.LEFT_THIGH_CM,
                    onValueChange = viewModel::updateField,
                    modifier = Modifier.weight(1f),
                    enabled = !state.saving,
                )
                MetricTextField(
                    value = state.draft.rightThighCm,
                    field = BodyMetricField.RIGHT_THIGH_CM,
                    onValueChange = viewModel::updateField,
                    modifier = Modifier.weight(1f),
                    enabled = !state.saving,
                )
            }
            OutlinedTextField(
                value = state.draft.notes,
                onValueChange = { viewModel.updateField(BodyMetricField.NOTES, it) },
                label = { Text(bodyMetricFieldLabel(BodyMetricField.NOTES)) },
                enabled = !state.saving,
                modifier = Modifier.fillMaxWidth(),
            )
            state.formError?.let { error ->
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            GymFiikPrimaryButton(
                text = stringResource(R.string.common_save),
                onClick = { viewModel.save(errorStrings) },
                enabled = canSubmitBodyMetricForm(state),
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showDatePicker) {
        // Fresh state per open: reopening restarts on the current date.
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = localDateToPickerMillis(state.date),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDatePicker = false
                        datePickerState.selectedDateMillis
                            ?.let { viewModel.updateDate(pickerMillisToLocalDate(it)) }
                    }
                ) {
                    Text(stringResource(R.string.common_ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun MetricTextField(
    value: String,
    field: BodyMetricField,
    onValueChange: (BodyMetricField, String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { onValueChange(field, it) },
        label = { Text(bodyMetricFieldLabel(field)) },
        singleLine = true,
        enabled = enabled,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier,
    )
}

@Composable
private fun bodyMetricFieldLabel(field: BodyMetricField): String =
    stringResource(
        when (field) {
            BodyMetricField.WEIGHT_KG -> R.string.metrics_field_weight_kg
            BodyMetricField.BODY_FAT_PERCENT -> R.string.metrics_field_body_fat_percent
            BodyMetricField.CHEST_CM -> R.string.metrics_field_chest_cm
            BodyMetricField.WAIST_CM -> R.string.metrics_field_waist_cm
            BodyMetricField.HIP_CM -> R.string.metrics_field_hip_cm
            BodyMetricField.LEFT_ARM_CM -> R.string.metrics_field_left_arm_cm
            BodyMetricField.RIGHT_ARM_CM -> R.string.metrics_field_right_arm_cm
            BodyMetricField.LEFT_THIGH_CM -> R.string.metrics_field_left_thigh_cm
            BodyMetricField.RIGHT_THIGH_CM -> R.string.metrics_field_right_thigh_cm
            BodyMetricField.NOTES -> R.string.exercise_notes
        },
    )
