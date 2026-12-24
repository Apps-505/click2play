package com.leclaude.click2play.media.playback

/**
 * Position de reprise d'un widget.
 *
 * @property clipIds playlist au moment de la pause : si elle a changé depuis, on repart du début.
 * @property index fichier en cours dans la playlist.
 * @property positionMs position dans ce fichier.
 */
data class SavedPosition(val clipIds: List<Long>, val index: Int, val positionMs: Int) {
    /** Position applicable à [currentClipIds], ou `null` si la playlist a changé. */
    fun applicableTo(currentClipIds: List<Long>): SavedPosition? =
        takeIf { clipIds == currentClipIds && index in currentClipIds.indices }
}

/** Lecture en cours dans [PlaybackService]. */
interface ActivePlayback {
    /** Widget en cours de chargement ou de lecture, ou `null`. */
    val widgetId: Int?

    /** Met en pause, position gardée ; sans effet si rien n'est lu. */
    fun pause()

    fun stop()
}

/**
 * Mémoire de lecture partagée par les instances successives de [PlaybackService].
 *
 * Gardée en mémoire seulement : perdue si Android ferme l'application.
 * Chaque widget garde sa propre position, y compris quand un autre widget joue.
 */
class PlaybackMemory {
    val tapPolicy = TapPolicy()

    /** Dernier widget mis en pause, tant que rien d'autre n'est lancé : c'est lui qui garde le focus audio. */
    var pausedWidgetId: Int? = null

    /** `null` quand aucun service n'est actif (ex. pendant une pause). */
    var activePlayback: ActivePlayback? = null

    private val positions = mutableMapOf<Int, SavedPosition>()

    fun save(widgetId: Int, position: SavedPosition) {
        positions[widgetId] = position
    }

    fun get(widgetId: Int): SavedPosition? = positions[widgetId]

    fun clear(widgetId: Int) {
        positions.remove(widgetId)
    }
}
