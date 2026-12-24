package com.leclaude.click2play.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import com.leclaude.click2play.core.di.ApplicationScope
import com.leclaude.click2play.domain.repository.WidgetRepository
import com.leclaude.click2play.media.playback.RemovedWidgetStopper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import org.koin.core.qualifier.named

/**
 * Récepteur système des widgets Click2Play.
 *
 * Quand un widget est retiré de l'écran d'accueil : arrête sa lecture et supprime sa configuration.
 */
class Click2PlayWidgetReceiver :
    GlanceAppWidgetReceiver(),
    KoinComponent {
    override val glanceAppWidget: GlanceAppWidget = Click2PlayWidget()

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        get<RemovedWidgetStopper>().onRemoved(appWidgetIds.toList())
        val widgetRepository: WidgetRepository = get()
        get<CoroutineScope>(named<ApplicationScope>()).launch {
            widgetRepository.delete(appWidgetIds.toList())
        }
    }
}
