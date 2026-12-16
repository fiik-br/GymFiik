package com.gymfiik.app

import android.app.Activity
import android.content.Intent

/**
 * Recarga de idioma: ao trocar o idioma do app, o processo inteiro é
 * reiniciado (DataStore já persistiu a escolha) para que `Resources`
 * nativos — system bars, pickers de data e o próprio Compose — sejam
 * recriados no novo locale. A escolha fica salva antes, então a tela
 * de avisos some no reinício.
 */
object GymActivity {
    const val RESTART_EXTRA = "gymfiik_restart_language"

    fun restartForLanguageChange(activity: Activity) {
        val intent = activity.intent ?: return
        intent.putExtra(RESTART_EXTRA, true)
        intent.addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION)
        activity.finish()
        activity.overridePendingTransition(0, 0)
        activity.startActivity(intent)
        activity.overridePendingTransition(0, 0)
    }
}
