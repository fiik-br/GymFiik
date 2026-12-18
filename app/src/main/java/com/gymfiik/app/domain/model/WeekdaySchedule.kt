package com.gymfiik.app.domain.model

import java.time.DayOfWeek
import java.time.LocalDate

/**
 * Agenda semanal de uma ficha: [WorkoutTemplate.weekdayMask] guarda um bit
 * por dia da semana (Segunda = bit 0 ... Domingo = bit 6). Máscara `0`
 * significa "sem dia fixo" — a ficha pode repetir em qualquer dia.
 */

/** Bit desta [day] dentro da máscara semanal. */
fun weekdayBit(day: DayOfWeek): Int = 1 shl day.ordinal

/** Máscara com [day] incluído (ou removido, quando [included] é falso). */
fun Int.withWeekday(day: DayOfWeek, included: Boolean): Int =
    if (included) this or weekdayBit(day) else this and weekdayBit(day).inv()

/** Verdadeiro quando [day] está marcado na máscara. */
fun Int.hasWeekday(day: DayOfWeek): Boolean = this and weekdayBit(day) != 0

/** Dias marcados na máscara, de Segunda a Domingo. */
fun Int.weekdays(): List<DayOfWeek> =
    DayOfWeek.entries.filter { hasWeekday(it) }

/** A ficha tem ao menos um dia fixo marcado? */
val WorkoutTemplate.hasWeekdaySchedule: Boolean get() = weekdayMask != 0

/** A ficha foi agendada explicitamente para [day]. */
fun WorkoutTemplate.isScheduledOn(day: DayOfWeek): Boolean =
    weekdayMask.hasWeekday(day)

/** Rótulo curto do dia (Seg, Ter, Qua, Qui, Sex, Sáb, Dom). */
fun weekdayShortLabel(day: DayOfWeek): String = when (day) {
    DayOfWeek.MONDAY -> "Seg"
    DayOfWeek.TUESDAY -> "Ter"
    DayOfWeek.WEDNESDAY -> "Qua"
    DayOfWeek.THURSDAY -> "Qui"
    DayOfWeek.FRIDAY -> "Sex"
    DayOfWeek.SATURDAY -> "Sáb"
    DayOfWeek.SUNDAY -> "Dom"
}

/**
 * Ficha sugerida para [day]: a primeira agendada para o dia; sem nenhuma
 * agendada, a primeira da lista (sem dia fixo vale para qualquer dia).
 */
fun templateForWeekday(templates: List<WorkoutTemplate>, day: DayOfWeek): WorkoutTemplate? =
    templates.firstOrNull { it.isScheduledOn(day) } ?: templates.firstOrNull()

/**
 * Data do treino "perdido" que um início representa, ou `null` quando o
 * treino é de hoje ou foi planejado para um dia à frente.
 *
 * Quando [selectedDay] é um dia anterior (o chip escolhido na Home),
 * vale essa data; dia à frente não conta como perdido. Sem dia anterior
 * escolhido, a agenda da própria ficha ([weekdayMask]) indica o último
 * dia agendado que já passou nesta semana (ou ontem, na virada da
 * semana), desde que a ficha não seja de hoje.
 */
fun missedWorkoutDate(
    today: LocalDate,
    selectedDay: DayOfWeek? = null,
    weekdayMask: Int = 0,
): LocalDate? {
    if (selectedDay != null && selectedDay != today.dayOfWeek) {
        val daysBack = (today.dayOfWeek.value - selectedDay.value + 7) % 7
        // Dia anterior nesta semana, ou ontem quando a semana acabou de virar.
        if (selectedDay.value < today.dayOfWeek.value || daysBack == 1) {
            return today.minusDays(daysBack.toLong())
        }
        return null
    }
    if (weekdayMask != 0 && !weekdayMask.hasWeekday(today.dayOfWeek)) {
        val monday = today.minusDays((today.dayOfWeek.value - DayOfWeek.MONDAY.value).toLong())
        for (daysBack in 1..6) {
            val date = today.minusDays(daysBack.toLong())
            if (date.isBefore(monday) && daysBack != 1) continue
            if (weekdayMask.hasWeekday(date.dayOfWeek)) return date
        }
    }
    return null
}
