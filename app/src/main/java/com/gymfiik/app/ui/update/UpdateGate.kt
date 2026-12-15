package com.gymfiik.app.ui.update

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle as collectAsState
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gymfiik.app.R
import com.gymfiik.app.ui.components.rememberReduceMotion
import com.gymfiik.app.ui.theme.LocalAccentColor

/**
 * Mini-aviso de nova versão dentro do app (não é notificação do
 * sistema): selo de aviso, novidades da release expansíveis,
 * "Agora não" por versão e download com progresso.
 */
@Composable
fun UpdateGate(
    viewModel: UpdateViewModel = viewModel(factory = UpdateViewModel.Factory),
    content: @Composable () -> Unit,
) {
    val update by viewModel.updateToShow.collectAsState()
    val download by viewModel.downloadState.collectAsState()
    val reduceMotion = rememberReduceMotion()
    var expanded by remember(update?.versionName) { mutableStateOf(false) }

    LaunchedEffect(Unit) { viewModel.checkOnOpen() }

    Box(modifier = Modifier.fillMaxSize()) {
        content()

        AnimatedVisibility(
            visible = update != null,
            enter = if (reduceMotion) fadeIn() else slideInVertically { -it / 2 },
            exit = if (reduceMotion) fadeOut() else slideOutVertically { -it / 2 },
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            val current = update ?: return@AnimatedVisibility
            val accent = LocalAccentColor.current
            val updateLabel = stringResource(R.string.update_new_available, current.versionName)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .semantics {
                        contentDescription = updateLabel
                    },
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Filled.Warning,
                                contentDescription = stringResource(R.string.update_warning_cd),
                                tint = accent,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f).padding(start = 10.dp)) {
                            Text(
                                text = stringResource(R.string.update_new_available, current.versionName),
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = if (expanded) stringResource(R.string.update_notes_of_version)
                                else stringResource(R.string.update_tap_details),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(onClick = { expanded = !expanded }) {
                            Text(if (expanded) stringResource(R.string.update_hide_news) else stringResource(R.string.update_notes_of_version))
                        }
                    }

                    AnimatedVisibility(
                        visible = expanded,
                        enter = if (reduceMotion) fadeIn() else expandVertically(),
                        exit = if (reduceMotion) fadeOut() else shrinkVertically(),
                    ) {
                        Text(
                            text = current.notes.ifBlank { stringResource(R.string.update_no_notes) },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .heightIn(max = 180.dp)
                                .verticalScroll(rememberScrollState()),
                        )
                    }

                    if (download.downloading) {
                        val progress = download.progress
                        if (progress != null) {
                            LinearProgressIndicator(
                                progress = { progress.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        } else {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                        Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                            TextButton(onClick = viewModel::cancelDownload) { Text(stringResource(R.string.common_cancel)) }
                        }
                    } else {
                        Row(
                            horizontalArrangement = Arrangement.End,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            TextButton(onClick = viewModel::dismissCurrent) { Text(stringResource(R.string.update_not_now)) }
                            Button(onClick = viewModel::downloadAndInstall) { Text(stringResource(R.string.update_now)) }
                        }
                    }
                }
            }
        }
    }

    if (download.error != null) {
        AlertDialog(
            onDismissRequest = viewModel::consumeDownloadError,
            title = { Text(stringResource(R.string.update_download_failed_title)) },
            text = { Text(download.error ?: "") },
            confirmButton = {
                TextButton(onClick = viewModel::consumeDownloadError) { Text(stringResource(R.string.common_ok)) }
            },
        )
    }

    if (download.needsInstallPermission) {
        AlertDialog(
            onDismissRequest = viewModel::dismissInstallPermission,
            title = { Text(stringResource(R.string.update_allow_install_title)) },
            text = {
                Text(stringResource(R.string.update_allow_install_desc))
            },
            confirmButton = {
                TextButton(onClick = viewModel::openInstallPermissionSettings) {
                    Text(stringResource(R.string.update_open_settings), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissInstallPermission) { Text(stringResource(R.string.update_not_now)) }
            },
        )
    }
}
