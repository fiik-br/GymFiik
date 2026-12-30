package com.gymfiik.app.ui.screens.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.gymfiik.app.R
import com.gymfiik.app.ui.components.formatDecimalValue
import com.gymfiik.app.ui.theme.LocalAccentColor
import com.gymfiik.app.ui.theme.LocalAppLocale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OneRmScreen(onBack: () -> Unit) {
    var weight by remember { mutableStateOf("") }
    var reps by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<Double?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val invalidInputMessage = stringResource(R.string.onerm_invalid_input)
    val invalidWeightMessage = stringResource(R.string.onerm_invalid_weight)
    val invalidRepsMessage = stringResource(R.string.onerm_invalid_reps)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.tool_1rm_load_kg)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.common_back))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            OutlinedTextField(
                value = weight,
                onValueChange = { weight = it; error = null },
                label = { Text(stringResource(R.string.tool_1rm_load_kg)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = reps,
                onValueChange = { reps = it; error = null },
                label = { Text(stringResource(R.string.tool_reps)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = {
                    val parsedWeight = weight.trim().replace(',', '.').toDoubleOrNull()
                    val parsedReps = reps.trim().toIntOrNull()
                    when {
                        parsedWeight == null || parsedReps == null -> {
                            error = invalidInputMessage
                            result = null
                        }
                        else -> try {
                            result = oneRmEpley(parsedWeight, parsedReps)
                            error = null
                        } catch (e: IllegalArgumentException) {
                            result = null
                            error = when (e.message) {
                                "A carga deve ser maior que zero" -> invalidWeightMessage
                                "As repetições devem estar entre 1 e 30" -> invalidRepsMessage
                                else -> e.message
                            }
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.tool_calculate))
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            result?.let { value ->
                Text(
                    text = stringResource(R.string.tool_1rm_estimated, formatDecimalValue(value, LocalAppLocale.current)),
                    style = MaterialTheme.typography.titleLarge,
                    color = LocalAccentColor.current,
                )
            }
            Text(
                text = stringResource(R.string.tool_1rm_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
