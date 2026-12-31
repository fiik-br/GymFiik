package com.gymfiik.app.data.reminder

import com.gymfiik.app.domain.model.WorkoutTemplate
import java.time.DayOfWeek

/** Regras puras dos lembretes locais (testáveis sem Android/WorkManager). */
object ReminderRules {
    const val BACKUP_OVERDUE_DAYS = 7L
    const val BACKUP_RENOTIFY_DAYS = 7L
    private const val DAY_MILLIS = 24L * 60L * 60L * 1000L

    /**
     * O lembrete de treino deve aparecer agora?
     *
     * - só quando ativado e ainda não enviado no mesmo dia;
     * - só quando existe ficha ativa elegível para o dia da semana
     *   (`weekdayMask == 0` = qualquer dia);
     * - se os dias de treino foram escolhidos em Configurações, o dia
     *   também precisa estar marcado lá;
     * - nunca quando já houve treino concluído hoje.
     */
    fun workoutReminderDue(
        enabled: Boolean,
        activeTemplates: List<WorkoutTemplate>,
        trainingWeekdaysMask: Int,
        dayOfWeek: DayOfWeek,
        alreadyFinishedToday: Boolean,
        lastNotifiedEpochDay: Long?,
        todayEpochDay: Long,
    ): Boolean {
        if (!enabled || alreadyFinishedToday) return false
        if (lastNotifiedEpochDay == todayEpochDay) return false
        if (activeTemplates.isEmpty()) return false
        val bit = 1 shl (dayOfWeek.value - 1)
        if (trainingWeekdaysMask != 0 && trainingWeekdaysMask and bit == 0) return false
        return activeTemplates.any { it.weekdayMask == 0 || it.weekdayMask and bit != 0 }
    }

    /** Última data de backup relevante: a mais recente entre manual e automático bem-sucedido. */
    fun effectiveLastBackupAt(manualBackupAt: Long?, autoBackupSuccessAt: Long?): Long? =
        listOfNotNull(manualBackupAt, autoBackupSuccessAt).maxOrNull()

    /**
     * O aviso de backup atrasado deve aparecer agora?
     *
     * Sem nenhum backup, conta o primeiro uso do app como referência.
     * Depois de avisar, espera [BACKUP_RENOTIFY_DAYS] antes de repetir
     * enquanto o backup continuar atrasado.
     */
    fun backupReminderDue(
        enabled: Boolean,
        lastBackupAt: Long?,
        firstUseAt: Long?,
        lastNotifiedAt: Long?,
        now: Long,
        overdueDays: Long = BACKUP_OVERDUE_DAYS,
        renotifyDays: Long = BACKUP_RENOTIFY_DAYS,
    ): Boolean {
        if (!enabled) return false
        val reference = lastBackupAt ?: firstUseAt ?: return false
        if (now - reference < overdueDays * DAY_MILLIS) return false
        if (lastNotifiedAt != null && now - lastNotifiedAt < renotifyDays * DAY_MILLIS) return false
        return true
    }
}
