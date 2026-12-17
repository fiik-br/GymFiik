package com.gymfiik.app.data.update

import kotlinx.coroutines.flow.Flow

/** Versão mais nova conhecida, guardada para o selo/mini-aviso entre aberturas. */
data class CachedUpdate(
    val versionName: String,
    val downloadUrl: String,
    val htmlUrl: String,
    val notes: String,
    val sizeBytes: Long? = null,
) {
    fun toRelease(): UpdateRelease = UpdateRelease(
        versionName = versionName,
        downloadUrl = downloadUrl,
        htmlUrl = htmlUrl,
        notes = notes,
        sizeBytes = sizeBytes,
    )
}

/**
 * Opções de verificações automáticas oferecidas na tela. `0` =
 * verificar em **toda abertura** do app (sem limite); os demais
 * limitam a N verificações por dia.
 */
val UPDATE_CHECKS_PER_DAY_OPTIONS = listOf(0, 1, 2, 4, 8)

/** Padrão: verificar a cada abertura — o app se mantém atualizado. */
const val DEFAULT_UPDATE_CHECKS_PER_DAY = 0

/**
 * Preferências do verificador de atualizações. Implementada pelo
 * `SettingsRepository` (mesmo DataStore); a interface mantém o
 * `UpdateManager` testável sem Android.
 */
interface UpdateStore {
    /** Checagem ligada pelo usuário; padrão ligado. */
    val updateChecksEnabled: Flow<Boolean>

    /** Máximo de verificações automáticas por dia (1, 2, 4 ou 8). */
    val updateChecksPerDay: Flow<Int>

    /** Epoch ms da última checagem bem-sucedida; 0 = nunca. */
    val lastUpdateCheckAt: Flow<Long>

    /** Versão que a pessoa dispensou com "Agora não"; null = nenhuma. */
    val dismissedUpdateVersion: Flow<String?>

    /** Última versão nova encontrada; null = nenhuma guardada. */
    val availableUpdate: Flow<CachedUpdate?>

    suspend fun setUpdateChecksEnabled(enabled: Boolean)
    suspend fun setUpdateChecksPerDay(perDay: Int)
    suspend fun setLastUpdateCheckAt(atMillis: Long)
    suspend fun setDismissedUpdateVersion(versionName: String?)
    suspend fun setAvailableUpdate(update: CachedUpdate?)
}
