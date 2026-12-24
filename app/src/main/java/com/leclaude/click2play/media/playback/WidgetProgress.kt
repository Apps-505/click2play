package com.leclaude.click2play.media.playback

import com.leclaude.click2play.domain.model.AudioClip
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Progression affichée autour d'un widget (sans dépendance Android, testée unitairement).
 *
 * @property clipIds playlist lue : après une modification, une progression figée n'a plus de sens.
 * @property step avancée dans la durée totale de la playlist, de 0 à [STEPS].
 */
data class WidgetProgress(val clipIds: List<Long>, val step: Int, val isPlaying: Boolean) {
    /** Faux si la playlist a changé depuis la pause : le prochain appui repartira du début. */
    fun appliesTo(currentClipIds: List<Long>): Boolean = isPlaying || clipIds == currentClipIds

    companion object {
        /** Un pas par demi-degré, soit environ un pixel sur le bord du rond : plus fin ne se verrait pas. */
        const val STEPS = 720

        /** Glance ne redessine pas un widget plus de 20 fois par seconde. */
        private const val MIN_INTERVAL_MS = 50L
        private const val MAX_INTERVAL_MS = 500L

        /** Délai entre deux relevés de position : le temps d'un pas, dans les limites utiles. */
        fun intervalMs(playlist: List<AudioClip>): Long =
            (playlist.sumOf { it.durationMs } / STEPS).coerceIn(MIN_INTERVAL_MS, MAX_INTERVAL_MS)

        /**
         * Progression au fichier [index] de [playlist], à la position [positionMs].
         * Un fichier sauté (illisible) compte comme lu.
         */
        fun at(playlist: List<AudioClip>, index: Int, positionMs: Int, isPlaying: Boolean): WidgetProgress {
            val totalMs = playlist.sumOf { it.durationMs }
            val currentMs = playlist.getOrNull(index)?.durationMs ?: 0
            // La durée enregistrée peut différer un peu de la durée réelle : on ne déborde pas sur le fichier suivant.
            val playedMs = playlist.take(index).sumOf { it.durationMs } + positionMs.toLong().coerceIn(0, currentMs)
            val step = if (totalMs > 0) (playedMs * STEPS / totalMs).toInt() else 0
            return WidgetProgress(playlist.map { it.id }, step, isPlaying)
        }
    }
}

/**
 * Progressions affichées, par widget. Gardées en mémoire seulement, comme les positions de [PlaybackMemory].
 */
class WidgetProgressStore {
    private val state = MutableStateFlow<Map<Int, WidgetProgress>>(emptyMap())
    val progresses: StateFlow<Map<Int, WidgetProgress>> = state.asStateFlow()

    operator fun get(widgetId: Int): WidgetProgress? = state.value[widgetId]

    /** Remplace la progression de [widgetId] ; `null` l'efface. */
    operator fun set(widgetId: Int, progress: WidgetProgress?) {
        state.value = if (progress == null) state.value - widgetId else state.value + (widgetId to progress)
    }
}
