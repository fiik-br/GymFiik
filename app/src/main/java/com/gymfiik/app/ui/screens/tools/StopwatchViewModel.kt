package com.gymfiik.app.ui.screens.tools

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class StopwatchUiState(
    val elapsedMillis: Long = 0L,
    val running: Boolean = false,
)

class StopwatchViewModel(
    private val now: () -> Long = { SystemClock.elapsedRealtime() },
) : ViewModel() {

    private val _state = MutableStateFlow(StopwatchUiState())
    val state: StateFlow<StopwatchUiState> = _state.asStateFlow()

    private var tickJob: Job? = null
    private var accumulatedMillis = 0L
    private var startedAtMillis = 0L

    fun start() {
        if (_state.value.running) return
        startedAtMillis = now()
        _state.update { it.copy(running = true) }
        tickJob = viewModelScope.launch {
            while (isActive) {
                delay(50L)
                val elapsed = accumulatedMillis + (now() - startedAtMillis)
                _state.update { it.copy(elapsedMillis = elapsed) }
            }
        }
    }

    fun pause() {
        if (!_state.value.running) return
        accumulatedMillis += now() - startedAtMillis
        tickJob?.cancel()
        tickJob = null
        _state.update { it.copy(elapsedMillis = accumulatedMillis, running = false) }
    }

    fun reset() {
        tickJob?.cancel()
        tickJob = null
        accumulatedMillis = 0L
        _state.update { StopwatchUiState() }
    }

    fun usePreset(seconds: Int) {
        require(seconds in PRESETS) { "Preset indisponível" }
        tickJob?.cancel()
        tickJob = null
        accumulatedMillis = seconds * 1_000L
        _state.update { StopwatchUiState(elapsedMillis = accumulatedMillis) }
    }

    override fun onCleared() {
        tickJob?.cancel()
        super.onCleared()
    }

    companion object {
        val PRESETS = listOf(30, 60, 90, 120)
    }
}
