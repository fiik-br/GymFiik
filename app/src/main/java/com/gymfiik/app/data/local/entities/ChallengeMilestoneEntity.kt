package com.gymfiik.app.data.local.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Marco pago de um desafio (tabela `challenge_milestones`), único por
 * (desafio, porcentagem): o XP entra no ranking pela soma destas
 * linhas, então reivindicar nunca duplica.
 */
@Entity(
    tableName = "challenge_milestones",
    foreignKeys = [
        ForeignKey(
            entity = DailyChallengeEntity::class,
            parentColumns = ["id"],
            childColumns = ["challengeId"],
            onDelete = ForeignKey.NO_ACTION,
        ),
    ],
    indices = [Index(value = ["challengeId", "percent"], unique = true)],
)
data class ChallengeMilestoneEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val challengeId: Long,
    val percent: Int,
    val xpAwarded: Int,
    val claimedAt: Long = System.currentTimeMillis(),
)
