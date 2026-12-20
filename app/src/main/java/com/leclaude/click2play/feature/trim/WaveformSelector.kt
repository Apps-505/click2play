package com.leclaude.click2play.feature.trim

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs

private enum class Handle { START, END }

/**
 * Forme d'onde avec deux poignées pour choisir le début et la fin de la sélection.
 *
 * @param peaks pics normalisés (0..1), un par colonne.
 * @param start début de la sélection, en fraction de la durée (0..1).
 * @param end fin de la sélection, en fraction de la durée (0..1).
 * @param playhead position de lecture (0..1), ou `null`.
 * @param onStartChange / onEndChange nouvelle position (0..1) d'une poignée déplacée.
 */
@Composable
fun WaveformSelector(
    peaks: FloatArray,
    start: Float,
    end: Float,
    playhead: Float?,
    onStartChange: (Float) -> Unit,
    onEndChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 160.dp,
    contentDescription: String? = null,
) {
    val colors = MaterialTheme.colorScheme
    val selectedColor = colors.primary
    val unselectedColor = colors.onSurface.copy(alpha = 0.25f)
    val handleColor = colors.tertiary
    val playheadColor = colors.error
    val currentStart by rememberUpdatedState(start)
    val currentEnd by rememberUpdatedState(end)
    var dragged by remember { mutableStateOf<Handle?>(null) }

    fun nearest(fraction: Float): Handle =
        if (abs(fraction - currentStart) <= abs(fraction - currentEnd)) Handle.START else Handle.END

    fun move(handle: Handle, fraction: Float) {
        if (handle == Handle.START) onStartChange(fraction) else onEndChange(fraction)
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .semantics { contentDescription?.let { this.contentDescription = it } }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val f = offset.x / size.width
                    move(nearest(f), f)
                }
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { offset -> dragged = nearest(offset.x / size.width) },
                    onDragEnd = { dragged = null },
                    onDragCancel = { dragged = null },
                    onDrag = { change, _ ->
                        change.consume()
                        dragged?.let { move(it, change.position.x / size.width) }
                    },
                )
            },
    ) {
        val w = size.width
        val h = size.height
        val mid = h / 2f
        if (peaks.isNotEmpty()) {
            val barWidth = w / peaks.size
            peaks.forEachIndexed { i, peak ->
                val x = i * barWidth
                val fraction = (i + 0.5f) / peaks.size
                val barHeight = (peak * h * 0.9f).coerceAtLeast(2f)
                drawRect(
                    color = if (fraction in start..end) selectedColor else unselectedColor,
                    topLeft = Offset(x, mid - barHeight / 2f),
                    size = Size((barWidth * 0.7f).coerceAtLeast(1f), barHeight),
                )
            }
        }
        // Poignées : barre verticale et pastille.
        val handleWidth = 4.dp.toPx()
        val knob = 14.dp.toPx()
        listOf(start, end).forEach { f ->
            val x = f * w
            drawRect(handleColor, Offset(x - handleWidth / 2, 0f), Size(handleWidth, h))
            drawRoundRect(
                color = handleColor,
                topLeft = Offset(x - knob / 2, h - knob),
                size = Size(knob, knob),
                cornerRadius = CornerRadius(knob / 2),
            )
        }
        playhead?.let { f ->
            drawRect(playheadColor, Offset(f * w - 1.dp.toPx(), 0f), Size(2.dp.toPx(), h))
        }
    }
}
