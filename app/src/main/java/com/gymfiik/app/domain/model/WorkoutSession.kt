package com.gymfiik.app.domain.model

data class WorkoutSession(
    val id: Long = 0,
    val templateId: Long? = null,
    val templateName: String? = null,
    val startedAt: Long = System.currentTimeMillis(),
    val finishedAt: Long? = null,
    val notes: String? = null,
    /**
     * Dia perdido (epochDay) escolhido ao iniciar a ficha por um dia
     * anterior; fica guardado na sessão em andamento para a pergunta
     * pós-treino sobreviver a voltar para a Home ou o processo morrer.
     * Null em treinos normais.
     */
    val missedDayEpochDay: Long? = null,
)

/**
 * One logged set joined to its session date and exercise name — the input
 * of the profile volume chart ("treinos e cargas" por dia/semana/mês/ano)
 * and of its details sheet. Volume of a point is [weightKg] × [reps].
 */
data class SessionVolumePoint(
    val sessionId: Long,
    val startedAt: Long,
    val exerciseName: String?,
    val weightKg: Double,
    val reps: Int,
)
