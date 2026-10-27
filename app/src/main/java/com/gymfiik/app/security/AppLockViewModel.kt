package com.gymfiik.app.security

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * State machine behind the app lock.
 *
 * Rules:
 *  - the app starts locked as soon as [enableLock] is called (only when the
 *    device has a secure lock screen to authenticate against);
 *  - a successful authentication unlocks it until the app stays
 *    [timeoutMillis] in the background;
 *  - being away for less than the timeout keeps it unlocked;
 *  - after a timeout re-lock the prompt is shown automatically once.
 *
 * The class is deliberately free of Android framework calls (the clock is
 * injected) so the timeout rules are covered by JVM unit tests.
 */
class AppLockViewModel(
    private val timeoutMillis: Long = DEFAULT_TIMEOUT_MILLIS,
    private val now: () -> Long = { System.nanoTime() / 1_000_000 },
) : ViewModel() {

    private val _isLocked = MutableStateFlow(false)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private val _authenticationInProgress = MutableStateFlow(false)
    val authenticationInProgress: StateFlow<Boolean> = _authenticationInProgress.asStateFlow()

    private var lockEnabled = false
    private var lastBackgroundedAt: Long? = null
    private var autoPromptPending = false

    /** Enables the lock on the first call; later calls (rotation) are no-ops. */
    fun enableLock() {
        if (lockEnabled) return
        lockEnabled = true
        lock()
    }

    fun onBackgrounded() {
        if (!lockEnabled) return
        lastBackgroundedAt = now()
    }

    fun onForegrounded() {
        if (!lockEnabled) return
        val backgroundedAt = lastBackgroundedAt ?: return
        lastBackgroundedAt = null
        if (now() - backgroundedAt >= timeoutMillis && !_authenticationInProgress.value) {
            lock()
        }
    }

    /** Returns true once per lock event, so the prompt is not re-shown on rotation. */
    fun consumeAutoPrompt(): Boolean {
        if (!autoPromptPending) return false
        autoPromptPending = false
        return true
    }

    fun onAuthenticationStarted() {
        _authenticationInProgress.value = true
    }

    fun onAuthenticationFinished() {
        _authenticationInProgress.value = false
    }

    fun onAuthenticationSucceeded() {
        _authenticationInProgress.value = false
        _isLocked.value = false
        lastBackgroundedAt = null
        autoPromptPending = false
    }

    private fun lock() {
        if (_isLocked.value) return
        _isLocked.value = true
        autoPromptPending = true
    }

    companion object {
        /** Re-lock after one minute away from the app. */
        const val DEFAULT_TIMEOUT_MILLIS = 60_000L
    }
}
