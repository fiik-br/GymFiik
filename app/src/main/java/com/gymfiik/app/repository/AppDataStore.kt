package com.gymfiik.app.repository

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore

/**
 * Único DataStore de preferências do app. Repositórios diferentes usam chaves
 * diferentes no mesmo arquivo — criar dois delegates para o mesmo nome no
 * mesmo processo é um erro em tempo de execução.
 */
internal val Context.appSettingsDataStore by preferencesDataStore(name = "gymfiik_settings")
