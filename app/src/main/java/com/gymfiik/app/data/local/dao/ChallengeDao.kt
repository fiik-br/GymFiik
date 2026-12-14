package com.gymfiik.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.gymfiik.app.data.local.entities.ChallengeMilestoneEntity
import com.gymfiik.app.data.local.entities.DailyChallengeEntity
import com.gymfiik.app.data.local.entities.WeeklyChestEntity
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

@Dao
interface ChallengeDao {

    // --------------------------------------------------------------
    // Desafios
    // --------------------------------------------------------------

    @Query("SELECT * FROM daily_challenges ORDER BY createdAt DESC, id DESC")
    fun observeChallenges(): Flow<List<DailyChallengeEntity>>

    @Query("SELECT * FROM daily_challenges ORDER BY id")
    suspend fun getAllChallenges(): List<DailyChallengeEntity>

    @Query("SELECT * FROM daily_challenges WHERE id = :id")
    suspend fun getChallengeById(id: Long): DailyChallengeEntity?

    @Insert
    suspend fun insertChallenge(challenge: DailyChallengeEntity): Long

    @Query("UPDATE daily_challenges SET completedAt = :completedAt WHERE id = :id AND completedAt IS NULL")
    suspend fun markChallengeCompleted(id: Long, completedAt: Long)

    @Query("UPDATE daily_challenges SET claimedAt = :claimedAt WHERE id = :id AND claimedAt IS NULL")
    suspend fun markChallengeClaimed(id: Long, claimedAt: Long)

    @Query("DELETE FROM daily_challenges WHERE id = :id")
    suspend fun deleteChallengeById(id: Long)

    @Query("DELETE FROM daily_challenges")
    suspend fun deleteAllChallenges()

    // --------------------------------------------------------------
    // Marcos pagos
    // --------------------------------------------------------------

    @Query("SELECT * FROM challenge_milestones ORDER BY claimedAt")
    fun observeMilestones(): Flow<List<ChallengeMilestoneEntity>>

    @Query("SELECT * FROM challenge_milestones ORDER BY id")
    suspend fun getAllMilestones(): List<ChallengeMilestoneEntity>

    @Query("SELECT * FROM challenge_milestones WHERE challengeId = :challengeId ORDER BY percent")
    suspend fun getMilestonesForChallenge(challengeId: Long): List<ChallengeMilestoneEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMilestone(milestone: ChallengeMilestoneEntity): Long

    @Query("DELETE FROM challenge_milestones WHERE challengeId = :challengeId")
    suspend fun deleteMilestonesForChallenge(challengeId: Long)

    @Query("DELETE FROM challenge_milestones")
    suspend fun deleteAllMilestones()

    // --------------------------------------------------------------
    // Baú semanal
    // --------------------------------------------------------------

    @Query("SELECT * FROM weekly_chests ORDER BY id")
    suspend fun getAllChests(): List<WeeklyChestEntity>

    @Query("SELECT * FROM weekly_chests WHERE weekStart = :weekStart LIMIT 1")
    fun observeChest(weekStart: LocalDate): Flow<WeeklyChestEntity?>

    @Query("SELECT * FROM weekly_chests WHERE weekStart = :weekStart LIMIT 1")
    suspend fun getChest(weekStart: LocalDate): WeeklyChestEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertChest(chest: WeeklyChestEntity): Long

    @Query("DELETE FROM weekly_chests")
    suspend fun deleteAllChests()
}
