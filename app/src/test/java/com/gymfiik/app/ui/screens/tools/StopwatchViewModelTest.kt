package com.gymfiik.app.ui.screens.tools

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class StopwatchViewModelTest {
    @Test
    fun presetSetsElapsedTime() {
        val vm = StopwatchViewModel(now = { 0L })
        vm.usePreset(90)
        assertEquals(90_000L, vm.state.value.elapsedMillis)
        assertFalse(vm.state.value.running)
    }

    @Test
    fun resetClearsPreset() {
        val vm = StopwatchViewModel(now = { 0L })
        vm.usePreset(120)
        vm.reset()
        assertEquals(0L, vm.state.value.elapsedMillis)
        assertFalse(vm.state.value.running)
    }
}
