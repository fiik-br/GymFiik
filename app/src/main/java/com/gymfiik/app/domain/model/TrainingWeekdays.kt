package com.gymfiik.app.domain.model

import java.time.DayOfWeek

/**
 * Dias da semana em que a pessoa treina, guardados como máscara de
 * bits (bit 0 = segunda … bit 6 = domingo). `0` = ainda não escolhido:
 * a sequência volta a valer em dias corridos.
 *
 * Com a máscara definida, a sequência diária não se perde nos dias de
 * descanso — só um dia de treino pulado quebra a sequência.
 */
object TrainingWeekdays {

    fun maskOf(days: Collection<DayOfWeek>): Int =
        days.fold(0) { acc, day -> acc or (1 shl (day.value - 1)) }

    fun daysOf(mask: Int): List<DayOfWeek> =
        DayOfWeek.entries.filter { mask and (1 shl (it.value - 1)) != 0 }

    fun toggle(mask: Int, day: DayOfWeek): Int = mask xor (1 shl (day.value - 1))

    fun countOf(mask: Int): Int = daysOf(mask).size

    /**
     * Dias sugeridos pela quantidade escolhida no onboarding: uma
     * distribuição comum da semana; dá para refinar em Configurações.
     */
    fun suggestedMask(count: Int): Int = when (count.coerceIn(1, 7)) {
        1 -> maskOf(listOf(DayOfWeek.MONDAY))
        2 -> maskOf(listOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY))
        3 -> maskOf(listOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY))
        4 -> maskOf(listOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY))
        5 -> maskOf(listOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY))
        6 -> maskOf(DayOfWeek.entries.filter { it != DayOfWeek.SUNDAY })
        else -> maskOf(DayOfWeek.entries)
    }
}