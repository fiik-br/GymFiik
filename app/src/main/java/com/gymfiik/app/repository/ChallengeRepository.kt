package com.gymfiik.app.repository

import androidx.room.withTransaction
import com.gymfiik.app.data.local.AppDatabase
import com.gymfiik.app.data.local.dao.ChallengeDao
import com.gymfiik.app.data.local.mappers.toDomain
import com.gymfiik.app.data.local.mappers.toEntity
import com.gymfiik.app.domain.model.CHALLENGE_DURATION_OPTIONS
import com.gymfiik.app.domain.model.ChallengeMilestone
import com.gymfiik.app.domain.model.ChallengeType
import com.gymfiik.app.domain.model.DailyChallenge
import com.gymfiik.app.domain.model.SessionVolumePoint
import com.gymfiik.app.domain.model.challengeMilestoneXp
import com.gymfiik.app.domain.model.challengeProgress
import com.gymfiik.app.domain.model.reachedMilestones
import com.gymfiik.app.domain.model.weekStart
import com.gymfiik.app.domain.model.weeklyChestRewardForWeek
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * Desafios pessoais, marcos pagos e baú semanal. O progresso é sempre
 * derivado do histórico; o repositório só grava a reivindicação de
 * cada marco (única por desafio/porcentagem) e a abertura do baú.
 */
class ChallengeRepository(
    private val challengeDao: ChallengeDao,
    private val database: AppDatabase,
    private val workoutRepository: WorkoutRepository,
    private val dailyRepository: DailyRepository,
    private val today: () -> LocalDate = { LocalDate.now() },
) {

    fun observeChallenges(): Flow<List<DailyChallenge>> =
        challengeDao.observeChallenges().map { list -> list.map { it.toDomain() } }

    fun observeMilestones(): Flow<List<ChallengeMilestone>> =
        challengeDao.observeMilestones().map { list -> list.map { it.toDomain() } }

    fun observeChest(weekStart: LocalDate = weekStart(today())): Flow<com.gymfiik.app.domain.model.WeeklyChest?> =
        challengeDao.observeChest(weekStart).map { it?.toDomain() }

    /** Progresso ao vivo de todos os desafios ativos. */
    fun observeProgresses(): Flow<List<com.gymfiik.app.domain.model.ChallengeProgress>> =
        combine(
            observeChallenges(),
            workoutRepository.observeSessions(),
            workoutRepository.observeSessionVolume(),
            dailyRepository.observeAllWater(),
            dailyRepository.observeCompletions(),
        ) { challenges, sessions, volume, water, completions ->
            val sessionPairs = sessions.map { it.startedAt to it.finishedAt }
            val byDate = water.associate { it.date to it.ml }
            val taskDates = completions.map { it.date }
            challenges.filter { it.completedAt == null }
                .map { challenge ->
                    challengeProgress(challenge, sessionPairs, volume, byDate, taskDates)
                }
        }

    suspend fun createChallenge(
        title: String,
        type: ChallengeType,
        target: Int,
        durationDays: Int,
        startDate: LocalDate = today(),
    ): Long {
        val cleanTitle = title.trim()
        require(cleanTitle.isNotBlank()) { "Informe o nome do desafio" }
        require(cleanTitle.length <= MAX_CHALLENGE_TITLE_LENGTH) { "O nome do desafio é muito longo" }
        require(target > 0) { "O alvo do desafio precisa ser maior que zero" }
        require(durationDays in CHALLENGE_DURATION_OPTIONS) { "Duração inválida" }
        return challengeDao.insertChallenge(
            DailyChallenge(
                title = cleanTitle,
                type = type,
                target = target,
                durationDays = durationDays,
                startDate = startDate,
            ).toEntity(),
        )
    }

    suspend fun deleteChallenge(challengeId: Long) = database.withTransaction {
        challengeDao.deleteMilestonesForChallenge(challengeId)
        challengeDao.deleteChallengeById(challengeId)
    }

    /**
     * Reivindica todos os marcos já alcançados do desafio (25/50/75/100),
     * pagando o XP de cada um uma única vez. Chamado ao abrir a tela e
     * após concluir a tarefa/sessão/água que alimenta o progresso.
     */
    suspend fun claimReachedMilestones(challengeId: Long): List<ChallengeMilestone> =
        database.withTransaction {
            val challenge = challengeDao.getChallengeById(challengeId)?.toDomain()
                ?: return@withTransaction emptyList()
            val sessions = workoutRepository.observeSessions().first()
            val volume = workoutRepository.observeSessionVolume().first()
            val water = dailyRepository.observeAllWater().first()
            val completions = dailyRepository.observeCompletions().first()
            val progress = challengeProgress(
                challenge = challenge,
                sessions = sessions.map { it.startedAt to it.finishedAt },
                volumePoints = volume,
                waterByDate = water.associate { it.date to it.ml },
                taskCompletionDates = completions.map { it.date },
            )
            val already = challengeDao.getMilestonesForChallenge(challengeId)
                .map { it.percent }.toSet()
            val claimed = mutableListOf<ChallengeMilestone>()
            reachedMilestones(progress).forEach { percent ->
                if (percent !in already) {
                    val milestone = ChallengeMilestone(
                        challengeId = challengeId,
                        percent = percent,
                        xpAwarded = challengeMilestoneXp(percent),
                    )
                    val id = challengeDao.insertMilestone(milestone.toEntity())
                    if (id > 0) claimed += milestone.copy(id = id)
                }
            }
            if (progress.completed && challengeDao.getChallengeById(challengeId)?.completedAt == null) {
                challengeDao.markChallengeCompleted(challengeId, System.currentTimeMillis())
                challengeDao.markChallengeClaimed(challengeId, System.currentTimeMillis())
            }
            claimed
        }

    /**
     * Abre o baú da semana atual, se a meta semanal já foi batida.
     * Uma abertura por semana; repetir devolve a recompensa já ganha.
     */
    suspend fun openWeeklyChestIfGoalMet(weeklyGoal: Int): com.gymfiik.app.domain.model.WeeklyChest? =
        database.withTransaction {
            val week = weekStart(today())
            challengeDao.getChest(week)?.let { return@withTransaction it.toDomain() }
            val done = dailyRepository.sessionsThisWeek(today())
            if (done < weeklyGoal.coerceAtLeast(1)) return@withTransaction null
            val reward = weeklyChestRewardForWeek(week)
            val chest = com.gymfiik.app.domain.model.WeeklyChest(
                weekStart = week,
                rewardLabel = reward.label,
                rewardXp = reward.xp,
            )
            val id = challengeDao.insertChest(chest.toEntity())
            if (id > 0) chest.copy(id = id) else challengeDao.getChest(week)?.toDomain()
        }

    companion object {
        const val MAX_CHALLENGE_TITLE_LENGTH = 80
    }
}
