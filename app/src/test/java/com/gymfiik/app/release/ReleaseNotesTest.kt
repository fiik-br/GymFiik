package com.gymfiik.app.release

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReleaseNotesTest {

    @Test
    fun cleanInstallRecordsWithoutShowing() {
        assertEquals(ReleaseNotesDecision.RECORD_CURRENT, releaseNotesDecision(null, 2))
    }

    @Test
    fun upgradeShowsNotes() {
        assertEquals(ReleaseNotesDecision.SHOW, releaseNotesDecision(1, 2))
    }

    @Test
    fun upgradeFromVersionWithoutStoredNotesShows() {
        assertEquals(ReleaseNotesDecision.SHOW, releaseNotesDecision(null, 2, isUpgrade = true))
    }

    @Test
    fun sameVersionDoesNotShow() {
        assertEquals(ReleaseNotesDecision.NONE, releaseNotesDecision(2, 2))
    }

    @Test
    fun newerInstallationDoesNotShow() {
        assertEquals(ReleaseNotesDecision.NONE, releaseNotesDecision(3, 2))
    }

    @Test
    fun currentNotesHaveUserFacingCopy() {
        assertTrue(CURRENT_RELEASE_NOTES.all { it.isNotBlank() && '!' !in it })
        assertEquals(9, CURRENT_RELEASE_NOTES.size)
    }

    @Test
    fun currentNotesDescribe015() {
        assertEquals(9, CURRENT_RELEASE_NOTES.size)
        assertTrue(CURRENT_RELEASE_NOTES.any { "Treino do dia" in it })
        assertTrue(CURRENT_RELEASE_NOTES.any { "Navegação" in it })
        assertTrue(CURRENT_RELEASE_NOTES.any { "grafite" in it })
        assertTrue(CURRENT_RELEASE_NOTES.any { "Modo escuro" in it })
        assertTrue(CURRENT_RELEASE_NOTES.any { "ícone animado" in it })
    }
}
