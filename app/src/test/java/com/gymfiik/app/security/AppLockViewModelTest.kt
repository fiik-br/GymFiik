package com.gymfiik.app.security

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLockViewModelTest {

    private var now = 1_000_000L
    private val viewModel = AppLockViewModel(
        timeoutMillis = AppLockViewModel.DEFAULT_TIMEOUT_MILLIS,
        now = { now },
    )

    @Test
    fun `starts unlocked and locks when enabled`() {
        assertFalse(viewModel.isLocked.value)
        viewModel.enableLock()
        assertTrue(viewModel.isLocked.value)
        assertTrue(viewModel.consumeAutoPrompt())
    }

    @Test
    fun `re-enabling on rotation does not relock an unlocked app`() {
        viewModel.enableLock()
        viewModel.onAuthenticationSucceeded()
        viewModel.enableLock()
        assertFalse(viewModel.isLocked.value)
    }

    @Test
    fun `less than one minute in background keeps the app unlocked`() {
        unlock()
        viewModel.onBackgrounded()
        now += AppLockViewModel.DEFAULT_TIMEOUT_MILLIS - 1
        viewModel.onForegrounded()
        assertFalse(viewModel.isLocked.value)
    }

    @Test
    fun `one minute in background re-locks the app`() {
        unlock()
        viewModel.onBackgrounded()
        now += AppLockViewModel.DEFAULT_TIMEOUT_MILLIS
        viewModel.onForegrounded()
        assertTrue(viewModel.isLocked.value)
        assertTrue(viewModel.consumeAutoPrompt())
    }

    @Test
    fun `longer than one minute in background re-locks the app`() {
        unlock()
        viewModel.onBackgrounded()
        now += AppLockViewModel.DEFAULT_TIMEOUT_MILLIS * 5
        viewModel.onForegrounded()
        assertTrue(viewModel.isLocked.value)
    }

    @Test
    fun `auto prompt is offered only once per lock event`() {
        viewModel.enableLock()
        assertTrue(viewModel.consumeAutoPrompt())
        assertFalse(viewModel.consumeAutoPrompt())
    }

    @Test
    fun `successful authentication unlocks and clears the background timer`() {
        unlock()
        viewModel.onBackgrounded()
        viewModel.onAuthenticationSucceeded()
        now += AppLockViewModel.DEFAULT_TIMEOUT_MILLIS * 3
        viewModel.onForegrounded()
        assertFalse(viewModel.isLocked.value)
    }

    @Test
    fun `authentication in progress prevents a timeout relock`() {
        unlock()
        viewModel.onAuthenticationStarted()
        viewModel.onBackgrounded()
        now += AppLockViewModel.DEFAULT_TIMEOUT_MILLIS * 2
        viewModel.onForegrounded()
        assertFalse(viewModel.isLocked.value)
    }

    @Test
    fun `cancelled authentication keeps the app locked`() {
        viewModel.enableLock()
        viewModel.onAuthenticationStarted()
        viewModel.onAuthenticationFinished()
        assertTrue(viewModel.isLocked.value)
        assertFalse(viewModel.authenticationInProgress.value)
    }

    private fun unlock() {
        viewModel.enableLock()
        viewModel.onAuthenticationStarted()
        viewModel.onAuthenticationSucceeded()
        assertFalse(viewModel.isLocked.value)
    }
}
