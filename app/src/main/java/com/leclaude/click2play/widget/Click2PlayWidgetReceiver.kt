package com.leclaude.click2play.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import com.leclaude.click2play.core.di.ApplicationScope
import com.leclaude.click2play.domain.repository.WidgetRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import org.koin.core.qualifier.named

/**
 * Récepteur système des widgets Click2Play.
 *
 * Supprime la configuration d'un widget quand il est retiré de l'écran d'accueil.
 */
class Click2PlayWidgetReceiver :
    GlanceAppWidgetReceiver(),
    KoinComponent {
    override val glanceAppWidget: GlanceAppWidget = Click2PlayWidget()

    override fun onDeleted(
        context: Context,
        appWidgetIds: IntArray,
    ) {
        super.onDeleted(context, appWidgetIds)
        val widgetRepository: WidgetRepository = get()
        get<CoroutineScope>(named<ApplicationScope>()).launch {
            widgetRepository.delete(appWidgetIds.toList())
        }
    }
}
