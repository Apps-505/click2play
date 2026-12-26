package com.leclaude.click2play.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.core.graphics.createBitmap
import androidx.core.graphics.get
import com.leclaude.click2play.core.util.ColorUtils
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Image de l'utilisateur prête à remplir le rond d'un widget.
 *
 * @property bitmap image posée sur la couleur de fond, donc sans transparence : rien n'est dessiné dessous.
 * @property circleArgb couleur du cercle de progression, choisie d'après les pixels qu'il recouvre.
 */
internal class DiscImage private constructor(val bitmap: Bitmap, val circleArgb: Int) {
    companion object {
        /** À appeler une fois par image : trop lent pour chaque pas du cercle. */
        fun of(source: Bitmap, backgroundArgb: Int): DiscImage {
            val bitmap = createBitmap(source.width, source.height)
            Canvas(bitmap).apply {
                drawColor(backgroundArgb)
                drawBitmap(source, 0f, 0f, null)
            }
            return DiscImage(bitmap, ColorUtils.contentColorFor(pixelsUnderCircle(bitmap)))
        }

        /** Le rond montre le plus grand carré centré de l'image. */
        private fun pixelsUnderCircle(bitmap: Bitmap): List<Int> {
            val radius = min(bitmap.width, bitmap.height) * WidgetLayout.CIRCLE_RADIUS_RATIO
            return List(SAMPLES) { index ->
                val angle = 2 * PI * index / SAMPLES
                val x = bitmap.width / 2 + (radius * cos(angle)).toInt()
                val y = bitmap.height / 2 + (radius * sin(angle)).toInt()
                bitmap[x.coerceIn(0, bitmap.width - 1), y.coerceIn(0, bitmap.height - 1)]
            }
        }

        private const val SAMPLES = 360
    }
}
