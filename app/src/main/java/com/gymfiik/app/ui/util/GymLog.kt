package com.gymfiik.app.ui.util

import android.content.Context
import android.util.Log
import com.gymfiik.app.R

/**
 * Mensagens de log do Logcat traduzidas para o idioma ativo do app.
 * Os logs diagnósticos não são strings de interface, mas deviam
 * acompanhar o idioma que a pessoa escolheu — e a tradução vive nos
 * recursos localizados, então basta pedir o resource id.
 */
object GymLog {
    fun e(context: Context, tag: String, resId: Int, message: String, throwable: Throwable? = null) {
        Log.e(tag, localized(context, resId, message), throwable)
    }

    fun w(context: Context, tag: String, resId: Int, message: String, throwable: Throwable? = null) {
        Log.w(tag, localized(context, resId, message), throwable)
    }

    fun i(context: Context, tag: String, resId: Int, message: String, throwable: Throwable? = null) {
        Log.i(tag, localized(context, resId, message), throwable)
    }

    private fun localized(context: Context, resId: Int, fallback: String): String =
        runCatching { context.getString(resId) }.getOrDefault(fallback)
}
