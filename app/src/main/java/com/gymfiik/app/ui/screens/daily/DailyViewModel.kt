package com.gymfiik.app.ui.screens.daily

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.gymfiik.app.GymFiikApplication
import com.gymfiik.app.domain.model.DailyTask
import com.gymfiik.app.domain.model.TaskCompletion
import com.gymfiik.app.domain.model.isScheduledOn
import com.gymfiik.app.repository.DailyRepository
import java.time.DayOfWeek
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Tarefas agendadas para [day] (máscara vazia = todo dia). */
internal fun tasksForDay(tasks: List<DailyTask>, day: DayOfWeek): List<DailyTask> =
    tasks.filter { it.isScheduledOn(day) }

/** Ids das tarefas já concluídas em [date]. */
internal fun completedTaskIds(completions: List<TaskCompletion>, date: LocalDate): Set<Long> =
    completions.filter { it.date == date }.map { it.taskId }.toSet()

data class DailyUiState(
    val tasks: List<DailyTask> = emptyList(),
    val completedToday: Set<Long> = emptySet(),
    val waterMl: Int = 0,
    val message: String? = null,
)

/** Estado das abas Água/Tarefas da sessão: tarefas do dia, XP e água. */
class DailyViewModel(
    private val repository: DailyRepository,
    private val today: () -> LocalDate = { LocalDate.now() },
) : ViewModel() {

    private val todayDate: LocalDate get() = today()
    private val notice = MutableStateFlow<String?>(null)

    val state: StateFlow<DailyUiState> = combine(
        repository.observeTasks(),
        repository.observeCompletions(),
        repository.observeWater(todayDate),
        notice,
    ) { tasks, completions, water, message ->
        DailyUiState(
            tasks = tasks,
            completedToday = completedTaskIds(completions, todayDate),
            waterMl = water?.ml ?: 0,
            message = message,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DailyUiState())

    fun createTask(title: String, weekdayMask: Int, xp: Int) {
        viewModelScope.launch {
            try {
                repository.createTask(title, weekdayMask, xp)
                notice.value = null
            } catch (e: Exception) {
                notice.value = e.message ?: "Não foi possível criar a tarefa"
            }
        }
    }

    fun toggleTask(task: DailyTask, completed: Boolean) {
        viewModelScope.launch {
            try {
                repository.setTaskCompleted(task, todayDate, completed)
                notice.value = null
            } catch (e: Exception) {
                notice.value = e.message ?: "Não foi possível concluir a tarefa"
            }
        }
    }

    fun deleteTask(task: DailyTask) {
        viewModelScope.launch {
            try {
                repository.deleteTask(task.id)
                notice.value = null
            } catch (e: Exception) {
                notice.value = e.message ?: "Não foi possível excluir a tarefa"
            }
        }
    }

    fun addWater(ml: Int) {
        viewModelScope.launch {
            try {
                repository.addWater(todayDate, ml)
                notice.value = null
            } catch (e: Exception) {
                notice.value = e.message ?: "Não foi possível registrar a água"
            }
        }
    }

    fun removeWater(ml: Int) {
        viewModelScope.launch {
            try {
                repository.removeWater(todayDate, ml)
                notice.value = null
            } catch (e: Exception) {
                notice.value = e.message ?: "Não foi possível remover a água"
            }
        }
    }

    fun clearMessage() {
        notice.value = null
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = checkNotNull(this[AndroidViewModelFactory.APPLICATION_KEY])
                val container = (application as GymFiikApplication).container
                DailyViewModel(container.dailyRepository)
            }
        }
    }
}
