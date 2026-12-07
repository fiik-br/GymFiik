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
 * Preferências do verificador de atualizações. Implementada pelo
 * `SettingsRepository` (mesmo DataStore); a interface mantém o
 * `UpdateManager` testável sem Android.
 */
interface UpdateStore {
    /** Checagem ligada pelo usuário; padrão ligado. */
    val updateChecksEnabled: Flow<Boolean>

    /** Epoch ms da última checagem bem-sucedida; 0 = nunca. */
    val lastUpdateCheckAt: Flow<Long>

    /** Versão que a pessoa dispensou com "Agora não"; null = nenhuma. */
    val dismissedUpdateVersion: Flow<String?>

    /** Última versão nova encontrada; null = nenhuma guardada. */
    val availableUpdate: Flow<CachedUpdate?>

    suspend fun setUpdateChecksEnabled(enabled: Boolean)
    suspend fun setLastUpdateCheckAt(atMillis: Long)
    suspend fun setDismissedUpdateVersion(versionName: String?)
    suspend fun setAvailableUpdate(update: CachedUpdate?)
}
