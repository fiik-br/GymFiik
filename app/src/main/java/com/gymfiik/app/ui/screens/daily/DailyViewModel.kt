package com.gymfiik.app.ui.screens.daily

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.gymfiik.app.GymFiikApplication
import com.gymfiik.app.R
import com.gymfiik.app.domain.model.DailyTask
import com.gymfiik.app.domain.model.TaskCompletion
import com.gymfiik.app.domain.model.WATER_GOAL_ML
import com.gymfiik.app.domain.model.WaterLog
import com.gymfiik.app.domain.model.isScheduledOn
import com.gymfiik.app.repository.DailyRepository
import com.gymfiik.app.ui.util.localizedString
import com.gymfiik.app.ui.util.localizedValidationMessage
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

/** Períodos do gráfico da aba Água. */
enum class WaterPeriod { SEMANA, MES, ANO }

/**
 * Uma barra do gráfico de água. [dayOfWeek] vale no período semanal,
 * [dayOfMonth] no mensal e [month] (1–12) no anual; a UI deriva o
 * rótulo localizado a partir daí.
 */
data class WaterBucket(
    val ml: Int,
    val isToday: Boolean = false,
    val dayOfWeek: DayOfWeek? = null,
    val dayOfMonth: Int? = null,
    val month: Int? = null,
)

/**
 * Barras de água de [period] em torno de [today]: semana atual
 * (segunda–domingo), mês atual (um dia por barra) ou ano atual
 * (soma por mês). Dias sem registro valem 0.
 */
internal fun waterBuckets(
    history: List<WaterLog>,
    period: WaterPeriod,
    today: LocalDate,
): List<WaterBucket> {
    val byDate = history.associateBy { it.date }
    fun mlOn(date: LocalDate): Int = byDate[date]?.ml ?: 0
    return when (period) {
        WaterPeriod.SEMANA -> {
            val monday = today.minusDays((today.dayOfWeek.value - DayOfWeek.MONDAY.value).toLong())
            (0..6).map { offset ->
                val date = monday.plusDays(offset.toLong())
                WaterBucket(ml = mlOn(date), isToday = date == today, dayOfWeek = date.dayOfWeek)
            }
        }
        WaterPeriod.MES -> {
            val first = today.withDayOfMonth(1)
            (1..today.lengthOfMonth()).map { day ->
                val date = first.withDayOfMonth(day)
                WaterBucket(ml = mlOn(date), isToday = date == today, dayOfMonth = day)
            }
        }
        WaterPeriod.ANO -> (1..12).map { month ->
            val first = today.withMonth(month).withDayOfMonth(1)
            val total = (1..first.lengthOfMonth()).sumOf { day -> mlOn(first.withDayOfMonth(day)) }
            WaterBucket(ml = total, month = month)
        }
    }
}

/** Dias já decorridos no período do gráfico (base da média diária). */
internal fun waterPeriodDays(period: WaterPeriod, today: LocalDate): Int = when (period) {
    WaterPeriod.SEMANA -> today.dayOfWeek.value - DayOfWeek.MONDAY.value + 1
    WaterPeriod.MES -> today.dayOfMonth
    WaterPeriod.ANO -> today.dayOfYear
}

/** Dias com registro batendo a meta de água dentro do período. */
internal fun waterDaysOnGoal(history: List<WaterLog>, period: WaterPeriod, today: LocalDate): Int {
    val from = when (period) {
        WaterPeriod.SEMANA -> today.minusDays((today.dayOfWeek.value - DayOfWeek.MONDAY.value).toLong())
        WaterPeriod.MES -> today.withDayOfMonth(1)
        WaterPeriod.ANO -> today.withDayOfYear(1)
    }
    val to = when (period) {
        WaterPeriod.SEMANA -> from.plusDays(6)
        WaterPeriod.MES -> from.plusMonths(1).minusDays(1)
        WaterPeriod.ANO -> from.plusYears(1).minusDays(1)
    }
    return history.count { !it.date.isBefore(from) && !it.date.isAfter(to) && it.ml >= WATER_GOAL_ML }
}

data class DailyUiState(
    val tasks: List<DailyTask> = emptyList(),
    val completedToday: Set<Long> = emptySet(),
    /** XP efetivamente pago hoje por tarefa (0 além do teto diário). */
    val completedXpToday: Map<Long, Int> = emptyMap(),
    val waterMl: Int = 0,
    val waterHistory: List<WaterLog> = emptyList(),
    val message: String? = null,
)

/** Estado das abas Água/Tarefas da sessão: tarefas do dia, XP e água. */
class DailyViewModel(
    private val repository: DailyRepository,
    private val today: () -> LocalDate = { LocalDate.now() },
    private val application: Application? = null,
) : ViewModel() {

    private val todayDate: LocalDate get() = today()
    private val notice = MutableStateFlow<String?>(null)

    val state: StateFlow<DailyUiState> = combine(
        repository.observeTasks(),
        repository.observeCompletions(),
        repository.observeWater(todayDate),
        repository.observeAllWater(),
        notice,
    ) { tasks, completions, water, waterHistory, message ->
        DailyUiState(
            tasks = tasks,
            completedToday = completedTaskIds(completions, todayDate),
            completedXpToday = completions
                .filter { it.date == todayDate }
                .associate { it.taskId to it.xpAwarded },
            waterMl = water?.ml ?: 0,
            waterHistory = waterHistory,
            message = message,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DailyUiState())

    fun createTask(title: String, weekdayMask: Int, xp: Int) {
        viewModelScope.launch {
            try {
                repository.createTask(title, weekdayMask, xp)
                notice.value = null
            } catch (e: Exception) {
                notice.value = application.localizedValidationMessage(e.message)
                    ?: application.localizedString(R.string.daily_error_create_task, "Não foi possível criar a tarefa")
            }
        }
    }

    fun toggleTask(task: DailyTask, completed: Boolean) {
        viewModelScope.launch {
            try {
                repository.setTaskCompleted(task, todayDate, completed)
                notice.value = null
            } catch (e: Exception) {
                notice.value = application.localizedValidationMessage(e.message)
                    ?: application.localizedString(R.string.daily_error_complete_task, "Não foi possível concluir a tarefa")
            }
        }
    }

    fun deleteTask(task: DailyTask) {
        viewModelScope.launch {
            try {
                repository.deleteTask(task.id)
                notice.value = null
            } catch (e: Exception) {
                notice.value = application.localizedValidationMessage(e.message)
                    ?: application.localizedString(R.string.daily_error_delete_task, "Não foi possível excluir a tarefa")
            }
        }
    }

    fun addWater(ml: Int) {
        viewModelScope.launch {
            try {
                repository.addWater(todayDate, ml)
                notice.value = null
            } catch (e: Exception) {
                notice.value = application.localizedValidationMessage(e.message)
                    ?: application.localizedString(R.string.daily_error_add_water, "Não foi possível registrar a água")
            }
        }
    }

    fun removeWater(ml: Int) {
        viewModelScope.launch {
            try {
                repository.removeWater(todayDate, ml)
                notice.value = null
            } catch (e: Exception) {
                notice.value = application.localizedValidationMessage(e.message)
                    ?: application.localizedString(R.string.daily_error_remove_water, "Não foi possível remover a água")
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
                DailyViewModel(
                    container.dailyRepository,
                    application = application as Application,
                )
            }
        }
    }
}
