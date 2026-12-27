package com.leclaude.click2play.media.playback

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.core.app.NotificationCompat
import com.leclaude.click2play.MainActivity
import com.leclaude.click2play.R

/** Notification de [PlaybackService] : son canal, son contenu et ses boutons. */
internal class PlaybackNotification(private val context: Context) {
    private val manager get() = context.getSystemService(NotificationManager::class.java)

    fun ensureChannel() {
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_playback),
                NotificationManager.IMPORTANCE_LOW,
            ),
        )
    }

    /** Remplace la notification de lecture par « En pause ». */
    fun showPaused(widgetName: String?, widgetId: Int) = manager.notify(ID, build(widgetName, widgetId, paused = true))

    fun cancel() = manager.cancel(ID)

    /** Notification de lecture, ou « En pause » avec Reprendre et Arrêter. */
    fun build(widgetName: String?, widgetId: Int, paused: Boolean): Notification {
        val openApp =
            PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE,
            )
        val builder =
            NotificationCompat
                .Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(widgetName?.takeIf { it.isNotBlank() } ?: context.getString(R.string.app_name))
                .setContentText(
                    context.getString(if (paused) R.string.notification_paused else R.string.notification_playing),
                )
                .setContentIntent(openApp)
                .addExtras(Bundle().apply { putInt(PlaybackIntents.EXTRA_APP_WIDGET_ID, widgetId) })
                .setOngoing(!paused)
                .setSilent(true)
                .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
        if (paused) {
            val resume =
                PendingIntent.getForegroundService(
                    context,
                    0,
                    PlaybackIntents.action(context, PlaybackIntents.ACTION_RESUME, widgetId),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
            builder.addAction(R.drawable.ic_play, context.getString(R.string.notification_resume), resume)
        }
        val stop =
            PendingIntent.getService(
                context,
                0,
                PlaybackIntents.action(context, PlaybackIntents.ACTION_STOP, widgetId),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
        builder.addAction(R.drawable.ic_stop, context.getString(R.string.notification_stop), stop)
        return builder.build()
    }

    companion object {
        const val ID = 1
        private const val CHANNEL_ID = "playback"
    }
}
