package com.leclaude.click2play.media.playback

import android.app.NotificationManager
import android.content.Context

/**
 * Arrête ce qui concerne un widget retiré de l'écran d'accueil : lecture, pause, notification et cercle.
 *
 * Singleton : pendant une pause, [PlaybackService] est arrêté et Android interdit de le relancer en arrière-plan.
 * À appeler depuis le thread principal.
 */
class RemovedWidgetStopper(
    private val context: Context,
    private val memory: PlaybackMemory,
    private val progress: ProgressReporter,
    private val focus: AudioFocusController,
) {
    /** Lecture en cours dans [PlaybackService]. */
    interface ActivePlayback {
        /** Widget en cours de chargement ou de lecture, ou `null`. */
        val widgetId: Int?

        fun stop()
    }

    /** `null` quand aucun service n'est actif (ex. pendant une pause). */
    var activePlayback: ActivePlayback? = null

    fun onRemoved(widgetIds: Collection<Int>) {
        activePlayback?.takeIf { it.widgetId in widgetIds }?.stop()
        if (memory.pausedWidgetId in widgetIds) {
            // Le focus gardé pendant la pause est rendu : la musique des autres applications reprend.
            memory.pausedWidgetId = null
            focus.abandon()
        }
        cancelNotificationOf(widgetIds)
        widgetIds.forEach {
            memory.clear(it)
            progress.clear(it)
        }
    }

    /** Lit le widget dans la notification elle-même : elle survit à la fermeture de l'application, pas la mémoire. */
    private fun cancelNotificationOf(widgetIds: Collection<Int>) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.activeNotifications
            .filter { it.id == PlaybackService.NOTIFICATION_ID }
            .filter { it.notification.extras.getInt(PlaybackService.EXTRA_APP_WIDGET_ID, NO_WIDGET) in widgetIds }
            .forEach { manager.cancel(it.id) }
    }

    private companion object {
        const val NO_WIDGET = -1
    }
}
