package com.gymfiik.app.data.local.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** Tarefa diária criada pela pessoa (tabela `daily_tasks`). */
@Entity(tableName = "daily_tasks")
data class DailyTaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    /** Bitmask Seg..Dom (0 = todos os dias). */
    @ColumnInfo(defaultValue = "0") val weekdayMask: Int = 0,
    /** XP pago ao concluir (cursor padrão 25). */
    @ColumnInfo(defaultValue = "25") val xp: Int = 25,
    val active: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
)
