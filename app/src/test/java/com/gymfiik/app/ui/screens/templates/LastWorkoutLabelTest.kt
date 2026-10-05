package com.gymfiik.app.ui.screens.templates

import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class LastWorkoutLabelTest {

    private val zone: ZoneId = ZoneId.of("America/Sao_Paulo")
    private val today: LocalDate = LocalDate.of(2026, 10, 5)
    private fun millisAt(date: LocalDate) =
        date.atStartOfDay(zone).toInstant().toEpochMilli()

    @Test
    fun `hoje quando o treino foi no mesmo dia`() {
        assertEquals("Último treino · hoje", lastWorkoutLabel(millisAt(today), today, zone))
    }

    @Test
    fun `ontem quando o treino foi no dia anterior`() {
        assertEquals(
            "Último treino · ontem",
            lastWorkoutLabel(millisAt(today.minusDays(1)), today, zone),
        )
    }

    @Test
    fun `ate 6 dias mostra quantos dias ha`() {
        assertEquals(
            "Último treino · há 3 dias",
            lastWorkoutLabel(millisAt(today.minusDays(3)), today, zone),
        )
    }

    @Test
    fun `a partir de uma semana vira semanas`() {
        assertEquals(
            "Último treino · há 2 semanas",
            lastWorkoutLabel(millisAt(today.minusDays(14)), today, zone),
        )
    }

    @Test
    fun `a partir de 30 dias vira meses`() {
        assertEquals(
            "Último treino · há 1 mês",
            lastWorkoutLabel(millisAt(today.minusDays(45)), today, zone),
        )
    }

    @Test
    fun `treino muito antigo mostra a data`() {
        assertEquals(
            "Último treino · 05/01/2026",
            lastWorkoutLabel(millisAt(LocalDate.of(2026, 1, 5)), today, zone),
        )
    }

    @Test
    fun `ficha nunca treinada`() {
        assertEquals("Ainda não treinada", lastWorkoutLabel(null, today, zone))
    }
}
