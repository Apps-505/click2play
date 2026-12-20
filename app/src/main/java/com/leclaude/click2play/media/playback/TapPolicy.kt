package com.leclaude.click2play.media.playback

/** Action à effectuer après un appui sur un widget. */
enum class TapAction {
    /** Mettre en pause le widget en cours de lecture. */
    PAUSE,

    /**
     * Reprendre à la position mémorisée si elle existe (et que la playlist n'a pas changé),
     * sinon partir du début.
     */
    RESUME_OR_START,

    /** Repartir du premier fichier (double appui). */
    RESTART,
}

/**
 * Règles d'appui sur un widget (sans dépendance Android, testées unitairement).
 *
 * - Un appui pendant la lecture du widget le met en pause.
 * - Un appui sur un widget à l'arrêt reprend où il s'était arrêté, ou part du début.
 * - Deux appuis sur le même widget à moins de [doubleTapWindowMs] relancent depuis le début.
 *
 * Le premier appui agit tout de suite : un double appui pendant la lecture coupe
 * le son une fraction de seconde avant de repartir du début.
 */
class TapPolicy(
    private val doubleTapWindowMs: Long = DEFAULT_DOUBLE_TAP_WINDOW_MS,
) {
    private val lastTapAt = mutableMapOf<Int, Long>()

    /**
     * @param nowMs horloge monotone (ex. `SystemClock.elapsedRealtime()`).
     * @param isPlayingThisWidget vrai si ce widget est en cours de lecture (ou de chargement).
     */
    fun onTap(
        widgetId: Int,
        nowMs: Long,
        isPlayingThisWidget: Boolean,
    ): TapAction {
        val previous = lastTapAt[widgetId]
        val isDoubleTap = previous != null && nowMs - previous in 0..doubleTapWindowMs
        // Après un double appui, on repart à zéro : un troisième appui rapide est un appui simple.
        if (isDoubleTap) lastTapAt.remove(widgetId) else lastTapAt[widgetId] = nowMs
        return when {
            isDoubleTap -> TapAction.RESTART
            isPlayingThisWidget -> TapAction.PAUSE
            else -> TapAction.RESUME_OR_START
        }
    }

    companion object {
        const val DEFAULT_DOUBLE_TAP_WINDOW_MS = 400L
    }
}
