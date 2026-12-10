package com.gymfiik.app.ui.screens.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle as collectAsState
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gymfiik.app.domain.model.DailyTask
import com.gymfiik.app.domain.model.TASK_XP_OPTIONS
import com.gymfiik.app.domain.model.WATER_GOAL_ML
import com.gymfiik.app.domain.model.WATER_PRESETS_ML
import com.gymfiik.app.domain.model.hasWeekday
import com.gymfiik.app.domain.model.isScheduledOn
import com.gymfiik.app.domain.model.weekdayShortLabel
import com.gymfiik.app.domain.model.weekdays
import com.gymfiik.app.domain.model.withWeekday
import com.gymfiik.app.ui.components.GymFiikPanel
import com.gymfiik.app.ui.components.GymFiikPanelDivider
import com.gymfiik.app.ui.components.GymFiikPanelRow
import com.gymfiik.app.ui.screens.daily.DailyViewModel
import com.gymfiik.app.ui.screens.daily.tasksForDay
import java.time.DayOfWeek
import java.time.LocalDate

/** Aba Água da sessão: total do dia, meta e atalhos de registro. */
@Composable
fun WaterTab(viewModel: DailyViewModel = viewModel(factory = DailyViewModel.Factory)) {
    val state by viewModel.state.collectAsState()
    val fraction = (state.waterMl.toFloat() / WATER_GOAL_ML).coerceIn(0f, 1f)
    val remaining = (WATER_GOAL_ML - state.waterMl).coerceAtLeast(0)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Água de hoje", style = MaterialTheme.typography.titleLarge)
        GymFiikPanel {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "${state.waterMl} ml",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                )
                LinearProgressIndicator(
                    progress = { fraction },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = if (remaining == 0) {
                        "Meta de $WATER_GOAL_ML ml atingida. Boa hidratação!"
                    } else {
                        "Faltam $remaining ml para a meta de $WATER_GOAL_ML ml."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                state.message?.let { message ->
                    Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        }
        Text("Registrar", style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WATER_PRESETS_ML.forEach { preset ->
                OutlinedButton(
                    onClick = { viewModel.addWater(preset) },
                    modifier = Modifier.weight(1f),
                ) { Text("+$preset ml") }
            }
        }
        TextButton(
            onClick = { viewModel.removeWater(250) },
            enabled = state.waterMl > 0,
        ) { Text("Remover um copo (−250 ml)") }
    }
}

/** Aba Tarefas da sessão: hábitos do dia com XP no ranking. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasksTab(viewModel: DailyViewModel = viewModel(factory = DailyViewModel.Factory)) {
    val state by viewModel.state.collectAsState()
    val today = LocalDate.now()
    val todayTasks = tasksForDay(state.tasks, today.dayOfWeek)
    val otherTasks = state.tasks.filterNot { it.isScheduledOn(today.dayOfWeek) }
    var showCreate by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text("Tarefas de hoje", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "${state.completedToday.count { id -> todayTasks.any { it.id == id } }}" +
                                " de ${todayTasks.size} concluídas · cada uma paga seu XP no ranking",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextButton(onClick = { showCreate = true }) { Text("Nova tarefa") }
                }
            }
            state.message?.let { message ->
                item(key = "message") {
                    Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
            if (todayTasks.isEmpty()) {
                item(key = "empty") {
                    Text(
                        text = "Nenhuma tarefa para hoje. Crie a primeira — por exemplo, " +
                            "tomar whey ou tomar creatina.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                items(todayTasks, key = { "today-${it.id}" }) { task ->
                    TaskRow(
                        task = task,
                        completed = task.id in state.completedToday,
                        onToggle = { checked -> viewModel.toggleTask(task, checked) },
                        onDelete = { viewModel.deleteTask(task) },
                    )
                }
            }
            if (otherTasks.isNotEmpty()) {
                item(key = "others-header") {
                    Text(
                        "Outros dias",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                items(otherTasks, key = { "other-${it.id}" }) { task ->
                    TaskRow(
                        task = task,
                        completed = false,
                        enabled = false,
                        onToggle = {},
                        onDelete = { viewModel.deleteTask(task) },
                    )
                }
            }
        }
    }

    if (showCreate) {
        CreateTaskDialog(
            onDismiss = { showCreate = false },
            onCreate = { title, mask, xp ->
                viewModel.createTask(title, mask, xp)
                showCreate = false
            },
        )
    }
}

@Composable
private fun TaskRow(
    task: DailyTask,
    completed: Boolean,
    enabled: Boolean = true,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = completed, onCheckedChange = onToggle, enabled = enabled)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (completed) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = scheduleLabel(task) + " · +${task.xp} XP",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "Excluir tarefa", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

private fun scheduleLabel(task: DailyTask): String =
    if (task.weekdayMask == 0) {
        "Todo dia"
    } else {
        task.weekdayMask.weekdays().joinToString(", ") { weekdayShortLabel(it) }
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateTaskDialog(
    onDismiss: () -> Unit,
    onCreate: (title: String, weekdayMask: Int, xp: Int) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var mask by remember { mutableStateOf(0) }
    var xp by remember { mutableStateOf(25) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nova tarefa diária") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Nome (ex.: tomar whey)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Dias da semana — nenhum marcado = todo dia", style = MaterialTheme.typography.labelLarge)
                DayOfWeek.entries.chunked(4).forEach { rowDays ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        rowDays.forEach { day ->
                            FilterChip(
                                selected = mask.hasWeekday(day),
                                onClick = { mask = mask.withWeekday(day, !mask.hasWeekday(day)) },
                                label = { Text(weekdayShortLabel(day)) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        repeat(4 - rowDays.size) {
                            androidx.compose.foundation.layout.Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
                Text("XP ao concluir", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TASK_XP_OPTIONS.forEach { option ->
                        FilterChip(
                            selected = xp == option,
                            onClick = { xp = option },
                            label = { Text("+$option XP") },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onCreate(title, mask, xp) },
                enabled = title.isNotBlank(),
            ) { Text("Criar tarefa") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        },
    )
}
