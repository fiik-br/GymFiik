package com.gymfiik.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.gymfiik.app.data.local.entities.DailyTaskEntity
import com.gymfiik.app.data.local.entities.TaskCompletionEntity
import com.gymfiik.app.data.local.entities.WaterLogEntity
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

@Dao
interface DailyDao {

    // --------------------------------------------------------------
    // Tarefas diárias
    // --------------------------------------------------------------

    @Query("SELECT * FROM daily_tasks WHERE active = 1 ORDER BY createdAt, id")
    fun observeTasks(): Flow<List<DailyTaskEntity>>

    @Query("SELECT * FROM daily_tasks ORDER BY id")
    suspend fun getAllTasks(): List<DailyTaskEntity>

    @Query("SELECT * FROM daily_tasks WHERE id = :id")
    suspend fun getTaskById(id: Long): DailyTaskEntity?

    @Insert
    suspend fun insertTask(task: DailyTaskEntity): Long

    @Query("DELETE FROM daily_tasks WHERE id = :id")
    suspend fun deleteTaskById(id: Long)

    @Query("DELETE FROM daily_tasks")
    suspend fun deleteAllTasks()

    // --------------------------------------------------------------
    // Conclusões (XP)
    // --------------------------------------------------------------

    @Query("SELECT * FROM task_completions ORDER BY date, id")
    fun observeCompletions(): Flow<List<TaskCompletionEntity>>

    @Query("SELECT * FROM task_completions ORDER BY id")
    suspend fun getAllCompletions(): List<TaskCompletionEntity>

    @Query("SELECT * FROM task_completions WHERE taskId = :taskId AND date = :date LIMIT 1")
    suspend fun getCompletion(taskId: Long, date: LocalDate): TaskCompletionEntity?

    @Query("SELECT COUNT(*) FROM task_completions WHERE date = :date AND xpAwarded > 0")
    suspend fun countPaidCompletionsOn(date: LocalDate): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCompletion(completion: TaskCompletionEntity): Long

    @Query("DELETE FROM task_completions WHERE taskId = :taskId AND date = :date")
    suspend fun deleteCompletion(taskId: Long, date: LocalDate)

    @Query("DELETE FROM task_completions WHERE taskId = :taskId")
    suspend fun deleteCompletionsForTask(taskId: Long)

    @Query("DELETE FROM task_completions")
    suspend fun deleteAllCompletions()

    // --------------------------------------------------------------
    // Água
    // --------------------------------------------------------------

    @Query("SELECT * FROM water_logs WHERE date = :date LIMIT 1")
    fun observeWater(date: LocalDate): Flow<WaterLogEntity?>

    @Query("SELECT * FROM water_logs WHERE date = :date LIMIT 1")
    suspend fun getWater(date: LocalDate): WaterLogEntity?

    @Query("SELECT * FROM water_logs ORDER BY id")
    suspend fun getAllWater(): List<WaterLogEntity>

    @Query("SELECT * FROM water_logs ORDER BY date")
    fun observeAllWater(): Flow<List<WaterLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWater(log: WaterLogEntity)

    @Query("DELETE FROM water_logs")
    suspend fun deleteAllWater()
}
