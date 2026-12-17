package com.gymfiik.app.data.update

import com.gymfiik.app.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Resultado de uma tentativa de checagem (automática ou manual). */
sealed interface UpdateCheckOutcome {
    data object Disabled : UpdateCheckOutcome
    data object Throttled : UpdateCheckOutcome
    data class Available(val update: CachedUpdate) : UpdateCheckOutcome
    data object UpToDate : UpdateCheckOutcome
    data class Failed(val detail: String) : UpdateCheckOutcome
}

/**
 * Deve consultar agora? `force` (botão manual) sempre consulta;
 * `checksPerDay == 0` (padrão) verifica em toda abertura, sem
 * throttle; os demais limitam a N consultas por dia.
 */
internal fun shouldCheckNow(
    lastCheckAt: Long,
    nowMillis: Long,
    force: Boolean,
    checksPerDay: Int = DEFAULT_UPDATE_CHECKS_PER_DAY,
): Boolean {
    if (checksPerDay <= 0) return true
    val intervalMs = UPDATE_CHECK_INTERVAL_MS / checksPerDay.coerceAtLeast(1)
    return force || lastCheckAt <= 0L || nowMillis - lastCheckAt >= intervalMs ||
        nowMillis < lastCheckAt
}

/** Duração de um dia em ms — base do cálculo de verificações por dia. */
const val UPDATE_CHECK_INTERVAL_MS: Long = 24L * 60L * 60L * 1000L

/** Versão guardada que deve virar mini-aviso: ligada, mais nova e não dispensada. */
internal fun visibleUpdate(
    enabled: Boolean,
    cached: CachedUpdate?,
    dismissedVersion: String?,
    currentVersion: String,
): CachedUpdate? {
    if (!enabled || cached == null) return null
    if (!ReleaseParser.isNewerVersion(cached.versionName, currentVersion)) return null
    if (cached.versionName == dismissedVersion) return null
    return cached
}

/**
 * Orquestra a checagem: verificação na abertura (a cada abertura no
 * padrão; throttle opcional de N por dia), cache da versão nova para o
 * selo entre aberturas e "Agora não" por versão. Falha de rede não
 * grava horário — a próxima abertura tenta de novo; o botão manual
 * sempre força e mostra o resultado.
 */
class UpdateManager(
    private val store: UpdateStore,
    private val checker: UpdateChecker,
    scope: CoroutineScope,
    private val currentVersion: String = BuildConfig.VERSION_NAME,
    private val nowMillis: () -> Long = { System.currentTimeMillis() },
) {
    private val validAvailable: Flow<CachedUpdate?> = store.availableUpdate.map { cached ->
        cached?.takeIf { ReleaseParser.isNewerVersion(it.versionName, currentVersion) }
    }

    /** Última versão nova conhecida (para o selo), mesmo dispensada. */
    val availableUpdate: StateFlow<CachedUpdate?> =
        validAvailable.stateIn(scope, SharingStarted.WhileSubscribed(5_000), null)

    /** Versão que vira mini-aviso agora (ligada, nova e não dispensada). */
    val updateToShow: StateFlow<CachedUpdate?> = combine(
        store.updateChecksEnabled,
        validAvailable,
        store.dismissedUpdateVersion,
    ) { enabled, cached, dismissed ->
        visibleUpdate(enabled, cached, dismissed, currentVersion)
    }.stateIn(scope, SharingStarted.WhileSubscribed(5_000), null)

    val checksEnabled: StateFlow<Boolean> =
        store.updateChecksEnabled.stateIn(scope, SharingStarted.WhileSubscribed(5_000), true)

    val checksPerDay: StateFlow<Int> =
        store.updateChecksPerDay.stateIn(
            scope,
            SharingStarted.WhileSubscribed(5_000),
            DEFAULT_UPDATE_CHECKS_PER_DAY,
        )

    val lastCheckAt: StateFlow<Long> =
        store.lastUpdateCheckAt.stateIn(scope, SharingStarted.WhileSubscribed(5_000), 0L)

    suspend fun checkNow(force: Boolean): UpdateCheckOutcome {
        if (!store.updateChecksEnabled.first()) return UpdateCheckOutcome.Disabled
        val now = nowMillis()
        val perDay = store.updateChecksPerDay.first()
        if (!shouldCheckNow(store.lastUpdateCheckAt.first(), now, force, perDay)) {
            return UpdateCheckOutcome.Throttled
        }

        return when (val result = checker.checkLatest(currentVersion)) {
            is UpdateCheckResult.Available -> {
                val release = result.release
                val cached = CachedUpdate(
                    versionName = release.versionName,
                    downloadUrl = release.downloadUrl,
                    htmlUrl = release.htmlUrl,
                    notes = ReleaseParser.cleanReleaseNotes(release.notes),
                    sizeBytes = release.sizeBytes,
                )
                store.setAvailableUpdate(cached)
                store.setLastUpdateCheckAt(now)
                UpdateCheckOutcome.Available(cached)
            }
            UpdateCheckResult.UpToDate -> {
                store.setAvailableUpdate(null)
                store.setLastUpdateCheckAt(now)
                UpdateCheckOutcome.UpToDate
            }
            is UpdateCheckResult.Failed -> UpdateCheckOutcome.Failed(result.detail)
        }
    }

    /** Checagem automática ao abrir; falha fica silenciosa para a UI. */
    suspend fun checkOnOpen() {
        checkNow(force = false)
    }

    suspend fun setEnabled(enabled: Boolean) {
        store.setUpdateChecksEnabled(enabled)
    }

    suspend fun setChecksPerDay(perDay: Int) {
        require(perDay in UPDATE_CHECKS_PER_DAY_OPTIONS) { "Frequência inválida" }
        store.setUpdateChecksPerDay(perDay)
    }

    suspend fun dismiss(versionName: String) {
        store.setDismissedUpdateVersion(versionName)
    }
}
