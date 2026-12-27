package com.leclaude.click2play.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.net.toUri
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.action.actionStartService
import androidx.glance.appwidget.provideContent
import com.leclaude.click2play.core.di.IoDispatcher
import com.leclaude.click2play.core.emoji.Emojis
import com.leclaude.click2play.domain.model.WidgetIcon
import com.leclaude.click2play.domain.repository.WidgetRepository
import com.leclaude.click2play.feature.widgetconfig.WidgetConfigActivity
import com.leclaude.click2play.media.playback.PlaybackIntents
import com.leclaude.click2play.media.playback.PlaybackService
import com.leclaude.click2play.media.playback.WidgetProgressStore
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import org.koin.core.qualifier.named

/**
 * Widget Click2Play, affiché par [WidgetContent].
 * Les appuis sont transmis à [PlaybackService] (lecture, pause, reprise, relance).
 */
class Click2PlayWidget :
    GlanceAppWidget(),
    KoinComponent {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        val repository: WidgetRepository = get()
        val ioDispatcher: CoroutineDispatcher = get(named<IoDispatcher>())

        val progresses = get<WidgetProgressStore>().progresses

        // Configuration (l'image n'est décodée que si elle change), complétée par la progression.
        val configured =
            repository
                .observeSettings(appWidgetId)
                .map { settings ->
                    settings?.let {
                        it.playlist.map { clip -> clip.id } to WidgetUiState(
                            name = it.name,
                            backgroundArgb = it.backgroundColorArgb,
                            icon = (it.icon as? WidgetIcon.Custom)?.let { icon ->
                                BitmapFactory.decodeFile(repository.fileOf(icon).absolutePath)
                                    ?.let { image -> DiscImage.of(image, it.backgroundColorArgb) }
                            },
                            emoji = (it.icon as? WidgetIcon.Emoji)?.let { icon -> Emojis.find(icon.id) },
                        )
                    }
                }.flowOn(ioDispatcher)
        val states =
            combine(configured, progresses.map { it[appWidgetId] }.distinctUntilChanged()) { widget, progress ->
                widget?.let { (clipIds, state) ->
                    state.copy(progressStep = progress?.takeIf { it.appliesTo(clipIds) }?.step)
                }
            }
        val initial = states.first()

        provideContent {
            val state by states.collectAsState(initial = initial)
            val clickAction =
                if (state != null) {
                    actionStartService(PlaybackIntents.tap(context, appWidgetId), isForegroundService = true)
                } else {
                    // Widget non configuré (ex. restauré d'une sauvegarde) : ouvrir la configuration.
                    actionStartActivity(configureIntent(context, appWidgetId))
                }
            WidgetContent(state, clickAction)
        }
    }

    private fun configureIntent(context: Context, appWidgetId: Int) = Intent(context, WidgetConfigActivity::class.java)
        .setData("click2play://configure/$appWidgetId".toUri())
        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}
