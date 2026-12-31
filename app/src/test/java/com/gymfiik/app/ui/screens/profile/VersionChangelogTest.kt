package com.gymfiik.app.ui.screens.profile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** O log de versões cobre do começo até a versão atual, sem buracos. */
class VersionChangelogTest {

    @Test
    fun entriesAreOrderedNewestFirstWithCurrentOnTop() {
        assertEquals("0.1.29", VERSION_CHANGELOG.first().version)
        assertEquals("0.1.0", VERSION_CHANGELOG.last().version)
        assertTrue(VERSION_CHANGELOG.all { it.highlight.isNotBlank() })
        assertTrue(
            VERSION_CHANGELOG.all { it.newItems.isNotEmpty() || it.fixItems.isNotEmpty() },
        )
    }

    @Test
    fun recentVersionsDescribeTheirChanges() {
        val byVersion = VERSION_CHANGELOG.associateBy { it.version }

        assertTrue(byVersion.getValue("0.1.13").newItems.any { "comemorativo" in it })
        assertTrue(byVersion.getValue("0.1.12").newItems.any { "Verificação" in it })
        assertTrue(byVersion.getValue("0.1.11").fixItems.any { "única vez" in it })
        assertTrue(byVersion.getValue("0.1.10").fixItems.any { "ranking" in it })
        assertTrue(byVersion.getValue("0.1.9").newItems.any { "16 KB" in it })
        assertTrue(byVersion.getValue("0.1.8").newItems.any { "Mini-aviso" in it })
        assertTrue(byVersion.getValue("0.1.7").newItems.any { "onboarding" in it.lowercase() })
        assertTrue(byVersion.getValue("0.1.6").newItems.any { "backup" in it.lowercase() })
        assertTrue("FORJA" in byVersion.getValue("0.1.4").highlight)
        assertTrue(byVersion.getValue("0.1.28").newItems.any { "idioma escolhido" in it })
        assertTrue(byVersion.getValue("0.1.28").newItems.any { "CSV" in it })
        assertTrue(byVersion.getValue("0.1.29").newItems.any { "Histórico" in it && "CSV" in it })
        assertTrue(byVersion.getValue("0.1.29").newItems.any { "1RM estimado" in it })
        assertTrue(byVersion.getValue("0.1.29").newItems.any { "Lembretes locais" in it })
        assertTrue(byVersion.getValue("0.1.29").newItems.any { "tela sempre ligada" in it })
    }
}
