package com.gymfiik.app.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TrendScaleTest {

    @Test
    fun `escala envolve min e max com folga de 5%`() {
        val (minValue, maxValue) = trendScale(listOf(80.0, 100.0))
        assertEquals(79.0, minValue, 0.001)
        assertEquals(101.0, maxValue, 0.001)
    }

    @Test
    fun `serie constante vira faixa artificial sem divisao por zero`() {
        val (minValue, maxValue) = trendScale(listOf(60.0, 60.0, 60.0))
        assertTrue(maxValue > minValue)
        assertEquals(59.0, minValue, 0.001)
        assertEquals(61.0, maxValue, 0.001)
    }

    @Test
    fun `lista vazia devolve faixa neutra`() {
        assertEquals(0.0 to 1.0, trendScale(emptyList()))
    }

    @Test
    fun `minimo e maximo reais definem a faixa`() {
        val values = listOf(50.0, 72.5, 61.0)
        val (minValue, maxValue) = trendScale(values)
        assertTrue(minValue < values.min())
        assertTrue(maxValue > values.max())
    }
}