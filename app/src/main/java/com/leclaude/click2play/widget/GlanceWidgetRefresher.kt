package com.leclaude.click2play.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.glance.appwidget.GlanceAppWidgetManager
import com.leclaude.click2play.domain.repository.WidgetRefresher
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

/** Implémentation Glance de [WidgetRefresher]. */
class GlanceWidgetRefresher
    constructor(
        private val context: Context,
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

/** Lie [WidgetRefresher] à son implémentation Glance. */
val widgetModule =
    module {
        singleOf(::GlanceWidgetRefresher) { bind<WidgetRefresher>() }
    }
