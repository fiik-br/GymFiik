package com.gymfiik.app.data.update

import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Throttle, cache e visibilidade do mini-aviso com lojas falsas. */
class UpdateManagerTest {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    private val now = 1_700_000_000_000L

    private fun manager(
        store: FakeStore,
        checker: UpdateChecker,
    ) = UpdateManager(
        store = store,
        checker = checker,
        scope = scope,
        currentVersion = "0.1.8",
        nowMillis = { now },
    )

    private fun release(version: String = "0.1.9") = UpdateRelease(
        versionName = version,
        downloadUrl = "https://example/app.apk",
        htmlUrl = "https://example/release",
        notes = "## Novidades\n- **Algo**",
        sizeBytes = 42L,
    )

    @Test
    fun disabledNeverChecks() = runBlocking {
        val store = FakeStore(enabled = false)
        var calls = 0
        val outcome = manager(store, FakeChecker { calls++; UpdateCheckResult.UpToDate })
            .checkNow(force = true)

        assertEquals(UpdateCheckOutcome.Disabled, outcome)
        assertEquals(0, calls)
    }

    @Test
    fun everyLaunchOptionChecksEvenRightAfterAPreviousCheck() = runBlocking {
        val store = FakeStore(lastCheckAt = now - 1_000L)
        store.checksPerDayState.value = 0
        var calls = 0
        val manager = manager(store, FakeChecker { calls++; UpdateCheckResult.UpToDate })

        assertEquals(UpdateCheckOutcome.UpToDate, manager.checkNow(force = false))
        assertEquals(1, calls)
    }

    @Test
    fun recentCheckIsThrottledUnlessForced() = runBlocking {
        val store = FakeStore(lastCheckAt = now - 1_000L)
        var calls = 0
        val manager = manager(store, FakeChecker { calls++; UpdateCheckResult.UpToDate })

        assertEquals(UpdateCheckOutcome.Throttled, manager.checkNow(force = false))
        assertEquals(0, calls)

        manager.checkNow(force = true)
        assertEquals(1, calls)
    }

    @Test
    fun availableCachesCleanedNotesAndTimestamp() = runBlocking {
        val store = FakeStore()
        val outcome = manager(store, FakeChecker { UpdateCheckResult.Available(release()) })
            .checkNow(force = false)

        assertTrue(outcome is UpdateCheckOutcome.Available)
        val cached = (outcome as UpdateCheckOutcome.Available).update
        assertEquals("0.1.9", cached.versionName)
        assertEquals("Novidades\nAlgo", cached.notes)
        assertEquals("0.1.9", store.cachedState.value?.versionName)
        assertEquals(now, store.lastCheckState.value)
    }

    @Test
    fun upToDateClearsTheCache() = runBlocking {
        val store = FakeStore(cached = CachedUpdate("0.1.9", "u", "h", "n"))
        val outcome = manager(store, FakeChecker { UpdateCheckResult.UpToDate })
            .checkNow(force = true)

        assertEquals(UpdateCheckOutcome.UpToDate, outcome)
        assertNull(store.cachedState.value)
        assertEquals(now, store.lastCheckState.value)
    }

    @Test
    fun failureKeepsPreviousState() = runBlocking {
        val store = FakeStore(cached = CachedUpdate("0.1.9", "u", "h", "n"), lastCheckAt = 5L)
        val outcome = manager(store, FakeChecker { UpdateCheckResult.Failed("IOException: timeout") })
            .checkNow(force = true)

        assertEquals(UpdateCheckOutcome.Failed("IOException: timeout"), outcome)
        assertEquals("0.1.9", store.cachedState.value?.versionName)
        assertEquals(5L, store.lastCheckState.value)
    }

    @Test
    fun visibleUpdateHonorsEnabledNewerAndDismissed() {
        val cached = CachedUpdate("0.1.9", "u", "h", "n", 1L)

        assertEquals(cached, visibleUpdate(true, cached, null, "0.1.8"))
        assertNull(visibleUpdate(false, cached, null, "0.1.8"))
        assertNull(visibleUpdate(true, cached, "0.1.9", "0.1.8"))
        assertNull(visibleUpdate(true, cached, null, "0.1.9"))
        assertNull(visibleUpdate(true, cached, null, "0.2.0"))
    }

    @Test
    fun gitHubCheckerMapsResponses() = runBlocking {
        val json = """
            {"tag_name":"v0.1.9","html_url":"h","body":"notas",
             "assets":[{"name":"GymFiik-0.1.9-release.apk","browser_download_url":"https://example/a.apk","size":7}]}
        """.trimIndent()
        val checker = GitHubUpdateChecker { json }

        assertTrue(checker.checkLatest("0.1.8") is UpdateCheckResult.Available)
        assertEquals(UpdateCheckResult.UpToDate, checker.checkLatest("0.1.9"))
        val failed = GitHubUpdateChecker { throw IOException("HTTP 403") }.checkLatest("0.1.8")
        assertEquals(UpdateCheckResult.Failed("IOException: HTTP 403"), failed)
    }

    @Test
    fun throttleDecision() {
        // Padrão (0) = a cada abertura: nunca throttle.
        assertTrue(shouldCheckNow(now - 1_000L, now, force = false))
        // 4x/dia = intervalo de 6h.
        assertTrue(shouldCheckNow(0L, now, force = false, checksPerDay = 4))
        assertTrue(!shouldCheckNow(now - 1_000L, now, force = false, checksPerDay = 4))
        assertTrue(shouldCheckNow(now - 1_000L, now, force = true, checksPerDay = 4))
        assertTrue(shouldCheckNow(now + 5_000L, now, force = false, checksPerDay = 4))
        assertTrue(shouldCheckNow(now - 7 * 3_600_000L, now, force = false, checksPerDay = 4))
        // 1x/dia = 24h: 7h atrás ainda está no intervalo.
        assertTrue(!shouldCheckNow(now - 7 * 3_600_000L, now, force = false, checksPerDay = 1))
        // 8x/dia = 3h: 4h atrás já pode de novo.
        assertTrue(shouldCheckNow(now - 4 * 3_600_000L, now, force = false, checksPerDay = 8))
    }

    private class FakeChecker(
        private val result: () -> UpdateCheckResult,
    ) : UpdateChecker {
        override suspend fun checkLatest(currentVersion: String): UpdateCheckResult = result()
    }

    private class FakeStore(
        enabled: Boolean = true,
        cached: CachedUpdate? = null,
        lastCheckAt: Long = 0L,
    ) : UpdateStore {
        val enabledState = MutableStateFlow(enabled)
        val checksPerDayState = MutableStateFlow(4)
        val cachedState = MutableStateFlow(cached)
        val lastCheckState = MutableStateFlow(lastCheckAt)
        val dismissed = MutableStateFlow<String?>(null)

        override val updateChecksEnabled: Flow<Boolean> = enabledState
        override val updateChecksPerDay: Flow<Int> = checksPerDayState
        override val lastUpdateCheckAt: Flow<Long> = lastCheckState
        override val dismissedUpdateVersion: Flow<String?> = dismissed
        override val availableUpdate: Flow<CachedUpdate?> = cachedState

        override suspend fun setUpdateChecksEnabled(value: Boolean) { enabledState.value = value }
        override suspend fun setUpdateChecksPerDay(perDay: Int) { checksPerDayState.value = perDay }
        override suspend fun setLastUpdateCheckAt(atMillis: Long) { lastCheckState.value = atMillis }
        override suspend fun setDismissedUpdateVersion(versionName: String?) { dismissed.value = versionName }
        override suspend fun setAvailableUpdate(update: CachedUpdate?) { cachedState.value = update }
    }

    @org.junit.After
    fun tearDownScope() {
        scope.cancel()
    }
}
