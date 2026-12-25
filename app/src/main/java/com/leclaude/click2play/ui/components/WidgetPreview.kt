package com.leclaude.click2play.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leclaude.click2play.R
import com.leclaude.click2play.core.di.IoDispatcher
import com.leclaude.click2play.core.emoji.Emojis
import com.leclaude.click2play.core.util.ColorUtils
import com.leclaude.click2play.widget.WidgetLayout
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject
import org.koin.core.qualifier.named
import java.io.File

/**
 * Aperçu d'un widget dans l'application (même rendu que sur l'écran d'accueil).
 *
 * @param iconFile image personnalisée, ou `null` pour le symbole de lecture.
 * @param size diamètre du rond.
 * @param showName affiche le nom sous le rond (s'il n'est pas vide).
 * @param emojiId emoji affiché s'il n'y a pas d'image.
 */
@Composable
fun WidgetPreview(
    name: String,
    backgroundArgb: Int,
    iconFile: File?,
    modifier: Modifier = Modifier,
    size: Dp = 72.dp,
    showName: Boolean = true,
    emojiId: String? = null,
) {
    WidgetPreview(name, backgroundArgb, iconFile?.let { rememberBitmap(it) }, modifier, size, showName, emojiId)
}

/** Variante avec l'image déjà chargée. */
@Composable
fun WidgetPreview(
    name: String,
    backgroundArgb: Int,
    icon: ImageBitmap?,
    modifier: Modifier = Modifier,
    size: Dp = 72.dp,
    showName: Boolean = true,
    emojiId: String? = null,
) {
    val emoji = emojiId?.let(Emojis::find)
    Column(modifier = modifier.width(size), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(size).clip(CircleShape).background(Color(backgroundArgb))) {
            if (icon != null) {
                Image(
                    bitmap = icon,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else if (emoji != null) {
                Image(
                    painter = painterResource(emoji.drawable),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize().padding(size * WidgetLayout.EMOJI_PADDING_RATIO),
                )
            } else {
                Image(
                    painter = painterResource(R.drawable.ic_widget_default),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize().padding(size * WidgetLayout.ICON_PADDING_RATIO),
                    // Symbole teinté en noir ou en blanc : lisible sur fond clair comme sur fond foncé.
                    colorFilter = ColorFilter.tint(Color(ColorUtils.contentColorFor(backgroundArgb))),
                )
            }
        }
        if (showName && name.isNotBlank()) {
            Text(
                text = name,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun rememberBitmap(
    file: File,
    ioDispatcher: CoroutineDispatcher = koinInject(named<IoDispatcher>()),
): ImageBitmap? {
    var bitmap by remember(file) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(file) {
        bitmap = withContext(ioDispatcher) { BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap() }
    }
    return bitmap
}
