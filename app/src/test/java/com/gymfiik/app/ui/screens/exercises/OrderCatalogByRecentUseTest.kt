package com.gymfiik.app.ui.screens.exercises

import com.gymfiik.app.domain.model.Exercise
import org.junit.Assert.assertEquals
import org.junit.Test

class OrderCatalogByRecentUseTest {

    private fun ex(id: Long, name: String) = Exercise(id = id, name = name)

    @Test
    fun `exercicios usados recentemente vem primeiro, mais recente primeiro`() {
        val catalog = listOf(ex(1, "Agachamento"), ex(2, "Supino"), ex(3, "Triceps"))
        val lastUsed = mapOf(1L to 100L, 2L to 300L, 3L to 200L)
        val ordered = orderCatalogByRecentUse(catalog, lastUsed)
        assertEquals(listOf("Supino", "Triceps", "Agachamento"), ordered.map { it.name })
    }

    @Test
    fun `nunca usados ficam no fim em ordem alfabetica`() {
        val catalog = listOf(ex(1, "Zumba"), ex(2, "Agachamento"), ex(3, "Supino"))
        val lastUsed = mapOf(2L to 100L)
        val ordered = orderCatalogByRecentUse(catalog, lastUsed)
        assertEquals(listOf("Agachamento", "Supino", "Zumba"), ordered.map { it.name })
    }

    @Test
    fun `sem historico nenhum a ordem alfabetica e preservada`() {
        val catalog = listOf(ex(1, "Supino"), ex(2, "Agachamento"))
        assertEquals(
            listOf("Agachamento", "Supino"),
            orderCatalogByRecentUse(catalog, emptyMap()).map { it.name },
        )
    }

    @Test
    fun `empate de uso (mesma sessao) desempata alfabeticamente`() {
        val catalog = listOf(ex(1, "B"), ex(2, "A"))
        val lastUsed = mapOf(1L to 50L, 2L to 50L)
        assertEquals(listOf("A", "B"), orderCatalogByRecentUse(catalog, lastUsed).map { it.name })
    }
}