package com.gymfiik.app.data.local.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

/** Baú semanal aberto (tabela `weekly_chests`), um por semana. */
@Entity(
    tableName = "weekly_chests",
    indices = [Index(value = ["weekStart"], unique = true)],
)
data class WeeklyChestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val weekStart: LocalDate,
    val rewardLabel: String,
    val rewardXp: Int,
    val openedAt: Long = System.currentTimeMillis(),
)
