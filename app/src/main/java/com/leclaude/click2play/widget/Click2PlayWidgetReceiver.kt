package com.leclaude.click2play.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import com.leclaude.click2play.core.di.ApplicationScope
import com.leclaude.click2play.domain.repository.WidgetRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Récepteur système des widgets Click2Play.
 *
 * Supprime la configuration d'un widget quand il est retiré de l'écran d'accueil.
 */
class Click2PlayWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = Click2PlayWidget()

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface ReceiverEntryPoint {
        fun widgetRepository(): WidgetRepository

        @ApplicationScope
        fun applicationScope(): CoroutineScope
    }

    override fun onDeleted(
        context: Context,
        appWidgetIds: IntArray,
    ) {
        super.onDeleted(context, appWidgetIds)
        val entryPoint =
            EntryPointAccessors.fromApplication(
                context.applicationContext,
                ReceiverEntryPoint::class.java,
            )
        entryPoint.applicationScope().launch {
            entryPoint.widgetRepository().delete(appWidgetIds.toList())
        }
    }
}
