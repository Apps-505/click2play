package com.leclaude.click2play.feature.trim

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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

/**
 * Forme d'onde avec deux poignées pour choisir le début et la fin de la sélection.
 *
 * - Une marge de [sidePadding] de chaque côté éloigne les poignées des bords de l'écran
 *   (où les gestes système de retour interfèrent).
 * - Le glissement est **relatif** : la poignée la plus proche du doigt bouge du même
 *   écart que lui, sans sauter sous le doigt au premier contact.
 *
 * @param peaks pics normalisés (0..1), un par colonne.
 * @param start début de la sélection, en fraction de la durée (0..1).
 * @param end fin de la sélection, en fraction de la durée (0..1).
 * @param playhead position de lecture (0..1), ou `null`.
 * @param onHandleMove nouvelle position (0..1) demandée pour une poignée.
 */
@Composable
fun WaveformSelector(
    peaks: FloatArray,
    start: Float,
    end: Float,
    playhead: Float?,
    onHandleMove: (TrimHandle, Float) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 160.dp,
    sidePadding: Dp = 28.dp,
    contentDescription: String? = null,
) {
    val colors = MaterialTheme.colorScheme
    val selectedColor = colors.primary
    val unselectedColor = colors.onSurface.copy(alpha = 0.25f)
    val handleColor = colors.tertiary
    val activeHandleColor = colors.error
    val playheadColor = colors.error
    val currentStart by rememberUpdatedState(start)
    val currentEnd by rememberUpdatedState(end)
    val currentOnMove by rememberUpdatedState(onHandleMove)
    var dragged by remember { mutableStateOf<TrimHandle?>(null) }
    var dragPosition by remember { mutableFloatStateOf(0f) }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .semantics { contentDescription?.let { this.contentDescription = it } }
            .pointerInput(sidePadding) {
                val pad = sidePadding.toPx()

                fun usableWidth() = (size.width - 2 * pad).coerceAtLeast(1f)

                fun xToFraction(x: Float) = (x - pad) / usableWidth()

                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        val f = xToFraction(offset.x)
                        val toStart = kotlin.math.abs(f - currentStart)
                        val toEnd = kotlin.math.abs(f - currentEnd)
                        // Poignées superposées : on choisit selon le côté du toucher.
                        val handle =
                            when {
                                toStart < toEnd -> TrimHandle.START
                                toEnd < toStart -> TrimHandle.END
                                f < currentStart -> TrimHandle.START
                                else -> TrimHandle.END
                            }
                        dragged = handle
                        dragPosition = if (handle == TrimHandle.START) currentStart else currentEnd
                    },
                    onDragEnd = { dragged = null },
                    onDragCancel = { dragged = null },
                    onHorizontalDrag = { change, dragAmount ->
                        val handle = dragged ?: return@detectHorizontalDragGestures
                        change.consume()
                        // Bornée par l'autre poignée : un retour du doigt fait repartir la poignée aussitôt.
                        val (min, max) = if (handle == TrimHandle.START) 0f to currentEnd else currentStart to 1f
                        dragPosition = (dragPosition + dragAmount / usableWidth()).coerceIn(min, max)
                        currentOnMove(handle, dragPosition)
                    },
                )
            },
    ) {
        val pad = sidePadding.toPx()
        val usable = (size.width - 2 * pad).coerceAtLeast(1f)
        val h = size.height
        val mid = h / 2f

        fun fx(f: Float) = pad + f * usable

        if (peaks.isNotEmpty()) {
            val barWidth = usable / peaks.size
            peaks.forEachIndexed { i, peak ->
                val fraction = (i + BAR_CENTER) / peaks.size
                val barHeight = (peak * h * MAX_BAR_HEIGHT_RATIO).coerceAtLeast(2f)
                drawRect(
                    color = if (fraction in start..end) selectedColor else unselectedColor,
                    topLeft = Offset(pad + i * barWidth, mid - barHeight / 2f),
                    size = Size((barWidth * BAR_FILL_RATIO).coerceAtLeast(1f), barHeight),
                )
            }
        }
        // Poignées : barre verticale et grande pastille en bas, plus facile à attraper.
        val barW = 3.dp.toPx()
        val knob = 22.dp.toPx()
        listOf(TrimHandle.START to start, TrimHandle.END to end).forEach { (handle, f) ->
            val x = fx(f)
            val color = if (dragged == handle) activeHandleColor else handleColor
            drawRect(color, Offset(x - barW / 2, 0f), Size(barW, h - knob / 2))
            drawRoundRect(
                color = color,
                topLeft = Offset(x - knob / 2, h - knob),
                size = Size(knob, knob),
                cornerRadius = CornerRadius(knob / 2),
            )
        }
        playhead?.let { f ->
            drawRect(playheadColor, Offset(fx(f) - 1.dp.toPx(), 0f), Size(2.dp.toPx(), h - knob))
        }
    }
}

/** Milieu d'une colonne de la forme d'onde, en fraction de sa largeur. */
private const val BAR_CENTER = 0.5f

/** Hauteur du pic le plus fort, en fraction de la hauteur du composant. */
private const val MAX_BAR_HEIGHT_RATIO = 0.8f

/** Largeur dessinée d'une barre, en fraction de sa colonne (le reste sépare les barres). */
private const val BAR_FILL_RATIO = 0.7f
