package com.leclaude.click2play.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.glance.appwidget.GlanceAppWidgetManager
import com.leclaude.click2play.domain.repository.WidgetRefresher
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject
import javax.inject.Singleton

/** Implémentation Glance de [WidgetRefresher]. */
@Singleton
class GlanceWidgetRefresher
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : WidgetRefresher {
        override suspend fun refresh(appWidgetId: Int) {
            val glanceId =
                runCatching {
                    GlanceAppWidgetManager(context).getGlanceIdBy(appWidgetId)
                }.getOrNull() ?: return
            Click2PlayWidget().update(context, glanceId)
        }

        override fun activeWidgetIds(): List<Int> =
            AppWidgetManager
                .getInstance(context)
                .getAppWidgetIds(ComponentName(context, Click2PlayWidgetReceiver::class.java))
                .toList()
    }

@Module
@InstallIn(SingletonComponent::class)
abstract class WidgetModule {
    @Binds
    abstract fun bindWidgetRefresher(impl: GlanceWidgetRefresher): WidgetRefresher
}
