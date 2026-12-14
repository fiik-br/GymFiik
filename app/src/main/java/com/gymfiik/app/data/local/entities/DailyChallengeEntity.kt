package com.gymfiik.app.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

/**
 * Desafio pessoal temporário (tabela `daily_challenges`). O progresso
 * é derivado do histórico; esta linha guarda só o contrato escolhido
 * pela pessoa e as datas de conclusão/reivindicação.
 */
@Entity(tableName = "daily_challenges")
data class DailyChallengeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    /** Nome de [ChallengeType] (ex.: SESSIONS). */
    val type: String,
    val target: Int,
    val durationDays: Int,
    val startDate: LocalDate,
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null,
    val claimedAt: Long? = null,
)
