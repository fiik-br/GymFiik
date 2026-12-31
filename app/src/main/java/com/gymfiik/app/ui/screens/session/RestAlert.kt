package com.gymfiik.app.ui.screens.session

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Aviso de descanso concluído: vibra e toca um bipe curto, respeitando o
 * modo silencioso do aparelho. O modo vibrar só vibra; o modo normal
 * vibra e toca. Não usa notificação nem permissão especial — apenas a
 * permissão normal VIBRATE.
 */
object RestAlert {
    private const val BEEP_DURATION_MS = 450
    private const val RELEASE_DELAY_MS = 700L

    fun notifyDone(context: Context) {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val ringerMode = audioManager?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL
        if (ringerMode == AudioManager.RINGER_MODE_SILENT) return
        vibrate(context)
        if (ringerMode == AudioManager.RINGER_MODE_NORMAL) {
            beep()
        }
    }

    private fun vibrate(context: Context) {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)
                ?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        } ?: return
        if (!vibrator.hasVibrator()) return
        vibrator.vibrate(
            VibrationEffect.createWaveform(longArrayOf(0L, 250L, 150L, 400L), -1),
        )
    }

    private fun beep() {
        val tone = runCatching {
            ToneGenerator(AudioManager.STREAM_NOTIFICATION, 80)
        }.getOrNull() ?: return
        runCatching {
            tone.startTone(ToneGenerator.TONE_PROP_BEEP2, BEEP_DURATION_MS)
        }.onFailure {
            tone.release()
            return
        }
        Handler(Looper.getMainLooper()).postDelayed({ tone.release() }, RELEASE_DELAY_MS)
    }
}
