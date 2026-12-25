package com.leclaude.click2play.widget

import android.content.Context
import android.graphics.Bitmap
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.unit.ColorProvider
import com.leclaude.click2play.R
import com.leclaude.click2play.core.emoji.Emoji
import com.leclaude.click2play.core.util.ColorUtils
import com.leclaude.click2play.media.playback.WidgetProgress

/**
 * Données d'affichage d'un widget, prêtes pour Glance.
 *
 * @property icon image de l'utilisateur, ou `null`.
 * @property emoji emoji affiché s'il n'y a pas d'image ; `null` : symbole de lecture.
 * @property progressStep avancée de la lecture, de 0 à [WidgetProgress.STEPS] ; `null` : pas de cercle.
 */
internal data class WidgetUiState(
    val name: String,
    val backgroundArgb: Int,
    val icon: Bitmap?,
    val progressStep: Int? = null,
    val emoji: Emoji? = null,
)

/**
 * Contenu d'un widget : un rond, avec le nom dessous s'il est renseigné et si la place le permet.
 *
 * @param state `null` si le widget n'est pas configuré.
 */
@Composable
internal fun WidgetContent(state: WidgetUiState?, clickAction: Action) {
    val context = LocalContext.current
    val size = LocalSize.current
    val label = state?.name?.trim() ?: context.getString(R.string.widget_not_configured)
    val labelHeight = if (WidgetLayout.showsLabel(label, size.height)) labelHeight(context) else 0.dp
    val diameter = min(size.width, size.height - labelHeight)

    Box(modifier = GlanceModifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            modifier = GlanceModifier.clickable(clickAction),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Disc(
                icon = state?.icon,
                emoji = state?.emoji,
                progressStep = state?.progressStep,
                backgroundArgb = state?.backgroundArgb ?: ColorUtils.DEFAULT_BACKGROUND,
                diameter = diameter,
                description = label.ifEmpty { context.getString(R.string.app_name) },
            )
            if (labelHeight > 0.dp) {
                AndroidRemoteViews(
                    remoteViews = RemoteViews(context.packageName, R.layout.widget_label).apply {
                        setTextViewText(R.id.widget_label, label)
                    },
                    modifier = GlanceModifier.fillMaxWidth().height(labelHeight),
                )
            }
        }
    }
}

/** Rond de couleur, avec l'image de l'utilisateur, un emoji ou le symbole de lecture, et cercle de progression. */
@Composable
private fun Disc(
    icon: Bitmap?,
    emoji: Emoji?,
    progressStep: Int?,
    backgroundArgb: Int,
    diameter: Dp,
    description: String,
) {
    val round = GlanceModifier.size(diameter).cornerRadius(diameter / 2)
    Box(modifier = round.background(Color(backgroundArgb)), contentAlignment = Alignment.Center) {
        if (icon != null) {
            Image(
                provider = ImageProvider(icon),
                contentDescription = description,
                contentScale = ContentScale.Crop,
                modifier = round,
            )
        } else if (emoji != null) {
            Image(
                provider = ImageProvider(emoji.drawable),
                contentDescription = description,
                modifier = GlanceModifier.fillMaxSize().padding(diameter * WidgetLayout.EMOJI_PADDING_RATIO),
            )
        } else {
            Image(
                provider = ImageProvider(R.drawable.ic_widget_default),
                contentDescription = description,
                modifier = GlanceModifier.fillMaxSize().padding(diameter * WidgetLayout.ICON_PADDING_RATIO),
                // Symbole teinté en noir ou en blanc, pour rester lisible sur tout fond.
                colorFilter = ColorFilter.tint(ColorProvider(Color(ColorUtils.contentColorFor(backgroundArgb)))),
            )
        }
        if (progressStep != null) {
            AndroidRemoteViews(
                remoteViews = RemoteViews(LocalContext.current.packageName, R.layout.widget_progress).apply {
                    setProgressBar(R.id.widget_progress, WidgetProgress.STEPS, progressStep, false)
                },
                modifier = GlanceModifier.size(diameter),
            )
        }
    }
}

/** Le nom suit la taille de police choisie dans Android : sa place aussi. */
private fun labelHeight(context: Context): Dp =
    WidgetLayout.LABEL_HEIGHT * context.resources.configuration.fontScale.coerceAtLeast(1f)

/** Règles de mise en page, partagées avec l'aperçu de l'application. */
object WidgetLayout {
    /**
     * Hauteur minimale du widget pour afficher le nom. En dessous (taille 1×1 sur la plupart
     * des lanceurs), seul le rond est visible.
     */
    val LABEL_MIN_HEIGHT = 100.dp

    /** Place réservée au nom sous le rond, à la taille de police normale. */
    val LABEL_HEIGHT = 20.dp

    /** Marge autour du symbole de lecture, en proportion du diamètre du rond. */
    const val ICON_PADDING_RATIO = 0.17f

    /** Marge autour d'un emoji : il ne touche jamais le cercle de progression. */
    const val EMOJI_PADDING_RATIO = 0.21f

    fun showsLabel(label: String, widgetHeight: Dp): Boolean = label.isNotBlank() && widgetHeight >= LABEL_MIN_HEIGHT
}
