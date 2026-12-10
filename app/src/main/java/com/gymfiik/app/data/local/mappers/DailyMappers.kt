package com.gymfiik.app.data.local.mappers

import com.gymfiik.app.data.local.entities.DailyTaskEntity
import com.gymfiik.app.data.local.entities.TaskCompletionEntity
import com.gymfiik.app.data.local.entities.WaterLogEntity
import com.gymfiik.app.domain.model.DailyTask
import com.gymfiik.app.domain.model.TaskCompletion
import com.gymfiik.app.domain.model.WaterLog

fun DailyTaskEntity.toDomain(): DailyTask = DailyTask(
    id = id,
    title = title,
    weekdayMask = weekdayMask,
    xp = xp,
    active = active,
    createdAt = createdAt,
)

fun DailyTask.toEntity(): DailyTaskEntity = DailyTaskEntity(
    id = id,
    title = title,
    weekdayMask = weekdayMask,
    xp = xp,
    active = active,
    createdAt = createdAt,
)

fun TaskCompletionEntity.toDomain(): TaskCompletion = TaskCompletion(
    id = id,
    taskId = taskId,
    date = date,
    xpAwarded = xpAwarded,
    completedAt = completedAt,
)

fun TaskCompletion.toEntity(): TaskCompletionEntity = TaskCompletionEntity(
    id = id,
    taskId = taskId,
    date = date,
    xpAwarded = xpAwarded,
    completedAt = completedAt,
)

fun WaterLogEntity.toDomain(): WaterLog = WaterLog(
    id = id,
    date = date,
    ml = ml,
)

fun WaterLog.toEntity(): WaterLogEntity = WaterLogEntity(
    id = id,
    date = date,
    ml = ml,
)
