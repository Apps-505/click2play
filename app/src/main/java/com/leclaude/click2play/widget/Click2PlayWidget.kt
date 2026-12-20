package com.leclaude.click2play.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.action.actionStartService
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.leclaude.click2play.R
import com.leclaude.click2play.core.util.ColorUtils
import com.leclaude.click2play.domain.model.WidgetIcon
import com.leclaude.click2play.domain.repository.WidgetRepository
import com.leclaude.click2play.feature.widgetconfig.WidgetConfigActivity
import com.leclaude.click2play.media.playback.PlaybackService
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

/** Données d'affichage d'un widget, prêtes pour Glance. */
private data class WidgetUiState(
    val name: String,
    val backgroundArgb: Int,
    val icon: Bitmap?,
)

/**
 * Widget Click2Play : une icône sur un fond coloré, et le nom dessous si la place le permet.
 * Un appui lance la playlist via [PlaybackService].
 */
class Click2PlayWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        val repository = EntryPointAccessors
            .fromApplication(context.applicationContext, WidgetEntryPoint::class.java)
            .widgetRepository()

        val states = repository.observeSettings(appWidgetId)
            .map { settings ->
                settings?.let {
                    WidgetUiState(
                        name = it.name,
                        backgroundArgb = it.backgroundColorArgb,
                        icon = (it.icon as? WidgetIcon.Custom)?.let { icon ->
                            BitmapFactory.decodeFile(repository.fileOf(icon).absolutePath)
                        },
                    )
                }
            }
            .flowOn(Dispatchers.IO)
        val initial = states.first()

        provideContent {
            val state by states.collectAsState(initial = initial)
            WidgetContent(context, appWidgetId, state)
        }
    }

    @Composable
    private fun WidgetContent(context: Context, appWidgetId: Int, state: WidgetUiState?) {
        val background = state?.backgroundArgb ?: ColorUtils.DEFAULT_BACKGROUND
        val contentColor = Color(ColorUtils.contentColorFor(background))
        val clickAction = if (state != null) {
            actionStartService(PlaybackService.playIntent(context, appWidgetId), isForegroundService = true)
        } else {
            // Widget non configuré (ex. restauré d'une sauvegarde) : ouvrir la configuration.
            actionStartActivity(configureIntent(context, appWidgetId))
        }
        val showLabel = LocalSize.current.height >= LABEL_MIN_HEIGHT
        val label = state?.name ?: context.getString(R.string.widget_not_configured)

        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .cornerRadius(16.dp)
                .background(Color(background))
                .clickable(clickAction),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = GlanceModifier.fillMaxSize().padding(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    provider = state?.icon?.let { ImageProvider(it) }
                        ?: ImageProvider(R.drawable.ic_widget_default),
                    contentDescription = label,
                    contentScale = ContentScale.Fit,
                    modifier = GlanceModifier.defaultWeight().fillMaxWidth(),
                )
                if (showLabel) {
                    Text(
                        text = label,
                        maxLines = 1,
                        style = TextStyle(
                            color = ColorProvider(contentColor),
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                        ),
                        modifier = GlanceModifier.fillMaxWidth().padding(top = 2.dp),
                    )
                }
            }
        }
    }

    private fun configureIntent(context: Context, appWidgetId: Int) =
        Intent(context, WidgetConfigActivity::class.java)
            .setData(Uri.parse("click2play://configure/$appWidgetId"))
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    companion object {
        /**
         * Hauteur minimale pour afficher le nom. En dessous (taille 1×1 sur la plupart
         * des lanceurs), seule l'icône est visible.
         */
        val LABEL_MIN_HEIGHT = 100.dp
    }
}
