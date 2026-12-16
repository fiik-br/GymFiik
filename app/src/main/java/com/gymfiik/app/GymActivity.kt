package com.gymfiik.app

import android.app.Activity

/**
 * Recarga de idioma: ao trocar o idioma, a escolha já está salva (o
 * espelho síncrono de [GymLocale] é commitado antes do aviso); aqui
 * apenas recriamos a Activity para que `attachBaseContext` reaplique o
 * novo locale em todos os recursos — Compose, diálogos do sistema,
 * pickers de data e Toasts.
 */
object GymActivity {

    fun restartForLanguageChange(activity: Activity) {
        activity.recreate()
    }
}
