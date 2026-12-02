package com.gymfiik.app.ui.screens.backup

import org.junit.Assert.assertEquals
import org.junit.Test

class AutoBackupUiHelpersTest {

    @Test
    fun intervalLabelsMatchTheChosenDays() {
        assertEquals("Todo dia", autoBackupIntervalLabel(1))
        assertEquals("A cada 3 dias", autoBackupIntervalLabel(3))
        assertEquals("A cada semana", autoBackupIntervalLabel(7))
    }
}
