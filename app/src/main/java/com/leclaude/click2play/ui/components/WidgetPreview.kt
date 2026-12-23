package com.leclaude.click2play.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leclaude.click2play.R
import com.leclaude.click2play.core.di.IoDispatcher
import com.leclaude.click2play.core.util.ColorUtils
import com.leclaude.click2play.domain.model.WidgetShape
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject
import org.koin.core.qualifier.named
import java.io.File

/**
 * Aperçu d'un widget dans l'application (même rendu que sur l'écran d'accueil).
 *
 * @param iconFile image personnalisée, ou `null` pour l'icône de l'application.
 * @param shape forme du fond.
 * @param showName affiche le nom sous l'icône (s'il n'est pas vide).
 */
@Composable
fun WidgetPreview(
    name: String,
    backgroundArgb: Int,
    iconFile: File?,
    shape: WidgetShape,
    modifier: Modifier = Modifier,
    size: Dp = 72.dp,
    showName: Boolean = true,
) {
    val bitmap = iconFile?.let { rememberBitmap(it) }
    val contentColor = Color(ColorUtils.contentColorFor(backgroundArgb))
    val isCircle = shape == WidgetShape.CIRCLE
    Box(
        modifier = modifier
            .size(size)
            .clip(if (isCircle) CircleShape else RoundedCornerShape(16.dp))
            .background(Color(backgroundArgb))
            .padding(if (isCircle) size * CIRCLE_PADDING_RATIO else 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            val iconModifier = Modifier.weight(1f, fill = false).fillMaxWidth()
            if (bitmap != null) {
                Image(bitmap = bitmap, contentDescription = null, modifier = iconModifier)
            } else {
                Image(
                    painter = painterResource(R.drawable.ic_widget_default),
                    contentDescription = null,
                    modifier = iconModifier,
                    // Icône teintée comme le texte : lisible sur fond clair comme sur fond foncé.
                    colorFilter = ColorFilter.tint(contentColor),
                )
            }
            if (showName && name.isNotBlank()) {
                Text(
                    text = name,
                    color = contentColor,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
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

/** Marge intérieure d'un widget rond, en fraction de sa taille : le contenu reste dans le cercle. */
private const val CIRCLE_PADDING_RATIO = 0.17f
