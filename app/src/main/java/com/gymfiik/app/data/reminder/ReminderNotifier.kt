package com.gymfiik.app.data.reminder

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.gymfiik.app.GymLocale
import com.gymfiik.app.MainActivity
import com.gymfiik.app.R

/** Canais e notificações locais dos lembretes (opt-in nas Configurações). */
object ReminderNotifier {
    const val CHANNEL_WORKOUT = "gymfiik_workout_reminder"
    const val CHANNEL_BACKUP = "gymfiik_backup_reminder"

    private const val NOTIFICATION_WORKOUT = 4101
    private const val NOTIFICATION_BACKUP = 4102

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_WORKOUT,
                context.getString(R.string.notification_channel_workout),
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_BACKUP,
                context.getString(R.string.notification_channel_backup),
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )
    }

    fun hasPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    }

    fun showWorkoutReminder(context: Context) {
        notify(
            context = context,
            id = NOTIFICATION_WORKOUT,
            channelId = CHANNEL_WORKOUT,
            titleId = R.string.reminder_workout_title,
            textId = R.string.reminder_workout_text,
        )
    }

    fun showBackupReminder(context: Context) {
        notify(
            context = context,
            id = NOTIFICATION_BACKUP,
            channelId = CHANNEL_BACKUP,
            titleId = R.string.reminder_backup_title,
            textId = R.string.reminder_backup_text,
        )
    }

    private fun notify(
        context: Context,
        id: Int,
        channelId: String,
        titleId: Int,
        textId: Int,
    ) {
        if (!hasPermission(context)) return
        val localized = GymLocale.wrap(context)
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        ensureChannels(localized)
        val intent = Intent(localized, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            context,
            id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = Notification.Builder(localized, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(localized.getString(titleId))
            .setContentText(localized.getString(textId))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        manager.notify(id, notification)
    }
}
