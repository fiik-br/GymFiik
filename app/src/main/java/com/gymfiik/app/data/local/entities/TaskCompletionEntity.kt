package com.gymfiik.app.data.local.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

/**
 * Uma conclusão de tarefa diária (tabela `task_completions`), única
 * por (tarefa, dia): concluir de novo no mesmo dia não paga XP outra
 * vez, e desmarcar apaga a linha (o XP derivado some junto).
 */
@Entity(
    tableName = "task_completions",
    foreignKeys = [
        ForeignKey(
            entity = DailyTaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.NO_ACTION,
        ),
    ],
    indices = [Index(value = ["taskId", "date"], unique = true)],
)
data class TaskCompletionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: Long,
    val date: LocalDate,
    val xpAwarded: Int,
    val completedAt: Long = System.currentTimeMillis(),
)
