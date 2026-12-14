package com.gymfiik.app.data.local.mappers

import com.gymfiik.app.data.local.entities.ChallengeMilestoneEntity
import com.gymfiik.app.data.local.entities.DailyChallengeEntity
import com.gymfiik.app.data.local.entities.WeeklyChestEntity
import com.gymfiik.app.domain.model.ChallengeMilestone
import com.gymfiik.app.domain.model.ChallengeType
import com.gymfiik.app.domain.model.DailyChallenge
import com.gymfiik.app.domain.model.WeeklyChest

fun DailyChallengeEntity.toDomain(): DailyChallenge = DailyChallenge(
    id = id,
    title = title,
    type = runCatching { ChallengeType.valueOf(type) }.getOrElse { ChallengeType.SESSIONS },
    target = target,
    durationDays = durationDays,
    startDate = startDate,
    createdAt = createdAt,
    completedAt = completedAt,
    claimedAt = claimedAt,
)

fun DailyChallenge.toEntity(): DailyChallengeEntity = DailyChallengeEntity(
    id = id,
    title = title,
    type = type.name,
    target = target,
    durationDays = durationDays,
    startDate = startDate,
    createdAt = createdAt,
    completedAt = completedAt,
    claimedAt = claimedAt,
)

fun ChallengeMilestoneEntity.toDomain(): ChallengeMilestone = ChallengeMilestone(
    id = id,
    challengeId = challengeId,
    percent = percent,
    xpAwarded = xpAwarded,
    claimedAt = claimedAt,
)

fun ChallengeMilestone.toEntity(): ChallengeMilestoneEntity = ChallengeMilestoneEntity(
    id = id,
    challengeId = challengeId,
    percent = percent,
    xpAwarded = xpAwarded,
    claimedAt = claimedAt,
)

fun WeeklyChestEntity.toDomain(): WeeklyChest = WeeklyChest(
    id = id,
    weekStart = weekStart,
    rewardLabel = rewardLabel,
    rewardXp = rewardXp,
    openedAt = openedAt,
)

fun WeeklyChest.toEntity(): WeeklyChestEntity = WeeklyChestEntity(
    id = id,
    weekStart = weekStart,
    rewardLabel = rewardLabel,
    rewardXp = rewardXp,
    openedAt = openedAt,
)
