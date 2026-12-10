package com.gymfiik.app.data.local.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

/** Total de água (ml) de um dia (tabela `water_logs`), um por dia. */
@Entity(
    tableName = "water_logs",
    indices = [Index(value = ["date"], unique = true)],
)
data class WaterLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: LocalDate,
    val ml: Int = 0,
)
