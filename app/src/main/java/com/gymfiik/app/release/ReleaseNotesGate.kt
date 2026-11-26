package com.gymfiik.app.release

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.gymfiik.app.BuildConfig
import com.gymfiik.app.repository.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Overlays version notes on the first launch after an update. A fresh
 * install records the current version and shows nothing. Dismissing without
 * confirming leaves the stored version untouched, so the notes can return
 * on the next process start.
 */
@Composable
fun ReleaseNotesGate(
    repository: SettingsRepository,
    isUpgrade: Boolean,
    content: @Composable () -> Unit,
) {
    var showNotes by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        val lastSeen = withContext(Dispatchers.IO) {
            repository.lastSeenReleaseNotesVersion.first()
        }
        when (releaseNotesDecision(lastSeen, BuildConfig.VERSION_CODE, isUpgrade)) {
            ReleaseNotesDecision.RECORD_CURRENT -> {
                withContext(Dispatchers.IO) {
                    runCatching {
                        repository.setLastSeenReleaseNotesVersion(BuildConfig.VERSION_CODE)
                    }
                }
            }
            ReleaseNotesDecision.SHOW -> showNotes = true
            ReleaseNotesDecision.NONE -> Unit
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        content()
        if (showNotes) {
            ReleaseNotesDialog(
                onDismiss = { showNotes = false },
                onConfirm = {
                    scope.launch {
                        withContext(Dispatchers.IO) {
                            runCatching {
                                repository.setLastSeenReleaseNotesVersion(BuildConfig.VERSION_CODE)
                            }
                        }
                        showNotes = false
                    }
                },
            )
        }
    }
}

@Composable
private fun ReleaseNotesDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "O que mudou na ${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column {
                CURRENT_RELEASE_NOTES.forEach { note ->
                    Text(
                        text = "• $note",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(vertical = 4.dp),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text("Entendi") }
        },
    )
}
