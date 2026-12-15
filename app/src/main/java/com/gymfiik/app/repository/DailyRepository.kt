package com.gymfiik.app.repository

import androidx.room.withTransaction
import com.gymfiik.app.data.local.AppDatabase
import com.gymfiik.app.data.local.dao.DailyDao
import com.gymfiik.app.data.local.mappers.toDomain
import com.gymfiik.app.data.local.mappers.toEntity
import com.gymfiik.app.domain.model.DailyTask
import com.gymfiik.app.domain.model.TASK_XP_OPTIONS
import com.gymfiik.app.domain.model.TaskCompletion
import com.gymfiik.app.domain.model.WaterLog
import com.gymfiik.app.domain.model.xpAwardForNewCompletion
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * Tarefas diárias (com XP no ranking) e registro de água. Tudo local:
 * concluir uma tarefa grava uma linha única por (tarefa, dia); o XP
 * entra no total do ranking pela soma dessas linhas, então desmarcar
 * desfaz o ponto sem conta paralela para dessincronizar.
 */
class DailyRepository(
    private val dailyDao: DailyDao,
    private val database: AppDatabase,
    private val workoutRepository: WorkoutRepository? = null,
    private val settingsRepository: SettingsRepository? = null,
) {

    /** Meta semanal configurada (sessões concluídas); padrão 3. */
    fun observeWeeklyGoal(): Flow<Int> =
        settingsRepository?.weeklyGoalSessions ?: kotlinx.coroutines.flow.flowOf(3)

    suspend fun setWeeklyGoal(goal: Int) {
        settingsRepository?.setWeeklyGoalSessions(goal)
    }

    /** Sessões concluídas na semana atual (segunda–domingo). */
    suspend fun sessionsThisWeek(today: LocalDate = LocalDate.now()): Int {
        val repository = workoutRepository ?: return 0
        val sessions = repository.observeSessions().first()
        return com.gymfiik.app.domain.model.countSessionsThisWeek(
            sessions.filter { it.finishedAt != null }.map { it.startedAt },
            today,
        )
    }

    fun observeTasks(): Flow<List<DailyTask>> =
        dailyDao.observeTasks().map { list -> list.map { it.toDomain() } }

    fun observeCompletions(): Flow<List<TaskCompletion>> =
        dailyDao.observeCompletions().map { list -> list.map { it.toDomain() } }

    fun observeWater(date: LocalDate): Flow<WaterLog?> =
        dailyDao.observeWater(date).map { it?.toDomain() }

    /** Todos os dias com água registrada (para a retrospectiva mensal). */
    fun observeAllWater(): Flow<List<WaterLog>> =
        dailyDao.observeAllWater().map { list -> list.map { it.toDomain() } }

    /**
     * Cria uma tarefa. [weekdayMask] 0 = todos os dias; [xp] precisa
     * estar entre as opções oferecidas na tela.
     */
    suspend fun createTask(title: String, weekdayMask: Int, xp: Int): Long {
        val cleanTitle = title.trim()
        require(cleanTitle.isNotBlank()) { "Informe o nome da tarefa" }
        require(cleanTitle.length <= MAX_TASK_TITLE_LENGTH) {
            "O nome da tarefa é muito longo"
        }
        require(xp in TASK_XP_OPTIONS) { "XP inválido" }
        require(weekdayMask in 0..MAX_WEEKDAY_MASK) { "Dias da semana inválidos" }
        return dailyDao.insertTask(
            DailyTask(title = cleanTitle, weekdayMask = weekdayMask, xp = xp).toEntity(),
        )
    }

    /** Apaga a tarefa e suas conclusões (o XP derivado some junto). */
    suspend fun deleteTask(taskId: Long) = database.withTransaction {
        dailyDao.deleteCompletionsForTask(taskId)
        dailyDao.deleteTaskById(taskId)
    }

    /**
     * Marca/desmarca a conclusão de [task] em [date]. Concluir paga o
     * XP da tarefa uma única vez naquele dia — só até
     * [MAX_XP_TASKS_PER_DAY] tarefas pagarem no dia (calendário local);
     * as demais concluem com 0 XP e a virada do dia libera de novo.
     * Desmarcar remove a linha (e o XP derivado some junto).
     */
    suspend fun setTaskCompleted(task: DailyTask, date: LocalDate, completed: Boolean) =
        database.withTransaction {
            if (completed) {
                if (dailyDao.getCompletion(task.id, date) == null) {
                    dailyDao.insertCompletion(
                        TaskCompletion(
                            taskId = task.id,
                            date = date,
                            xpAwarded = xpAwardForNewCompletion(
                                paidCompletionsToday = dailyDao.countPaidCompletionsOn(date),
                                taskXp = task.xp,
                            ),
                        ).toEntity(),
                    )
                }
            } else {
                dailyDao.deleteCompletion(task.id, date)
            }
        }

    /** Soma [ml] à água do dia (cria o registro se ainda não existir). */
    suspend fun addWater(date: LocalDate, ml: Int) {
        require(ml > 0) { "Quantidade inválida" }
        database.withTransaction {
            val current = dailyDao.getWater(date)
            dailyDao.upsertWater(
                WaterLog(date = date, ml = (current?.ml ?: 0) + ml).toEntity(),
            )
        }
    }

    /** Remove [ml] da água do dia, sem deixar o total negativo. */
    suspend fun removeWater(date: LocalDate, ml: Int) {
        require(ml > 0) { "Quantidade inválida" }
        database.withTransaction {
            val current = dailyDao.getWater(date) ?: return@withTransaction
            val next = (current.ml - ml).coerceAtLeast(0)
            dailyDao.upsertWater(current.copy(ml = next))
        }
    }

    companion object {
        const val MAX_TASK_TITLE_LENGTH = 80
        const val MAX_WEEKDAY_MASK = 0x7F
    }
}
