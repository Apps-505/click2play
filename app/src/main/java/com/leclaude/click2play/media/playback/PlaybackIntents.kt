package com.leclaude.click2play.media.playback

import android.content.Context
import android.content.Intent
import androidx.core.net.toUri

/** Intentions reçues par [PlaybackService]. */
object PlaybackIntents {
    const val ACTION_TAP = "com.leclaude.click2play.action.TAP"
    const val ACTION_RESUME = "com.leclaude.click2play.action.RESUME"
    const val ACTION_STOP = "com.leclaude.click2play.action.STOP"
    const val EXTRA_APP_WIDGET_ID = "appWidgetId"

    /** Intention envoyée par l'appui sur un widget. */
    fun tap(context: Context, appWidgetId: Int): Intent = action(context, ACTION_TAP, appWidgetId)

    /** Intention d'une action de la notification ou du widget, distincte pour chaque widget. */
    fun action(context: Context, action: String, appWidgetId: Int): Intent =
        Intent(context, PlaybackService::class.java)
            .setAction(action)
            // Donnée unique par widget et par action : chaque PendingIntent reste distinct.
            .setData("click2play://widget/$appWidgetId/$action".toUri())
            .putExtra(EXTRA_APP_WIDGET_ID, appWidgetId)
}
