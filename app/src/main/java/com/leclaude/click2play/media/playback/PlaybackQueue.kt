package com.leclaude.click2play.media.playback

/**
 * File de lecture du widget en cours (sans dépendance Android, testée unitairement).
 *
 * Les décisions liées aux appuis (pause, reprise, double appui) sont dans [TapPolicy] ;
 * cette classe ne fait qu'avancer dans la playlist.
 */
class PlaybackQueue<T> {
    var appWidgetId: Int? = null
        private set

    var items: List<T> = emptyList()
        private set

    var index: Int = -1
        private set

    /** Fichier en cours, ou `null` si la lecture est terminée ou arrêtée. */
    val current: T? get() = items.getOrNull(index)

    /** Fichier qui suivra, ou `null` si [current] est le dernier. */
    val upcoming: T? get() = if (isActive) items.getOrNull(index + 1) else null

    val isActive: Boolean get() = current != null

    /** Remplace la file par la playlist de [widgetId] et se place sur le premier fichier. */
    fun start(widgetId: Int, playlist: List<T>): T? = startAt(widgetId, playlist, 0)

    /**
     * Remplace la file par la playlist de [widgetId] et se place sur [startIndex].
     *
     * @return le fichier à lire, ou `null` (file vidée) si l'index est hors de la playlist.
     */
    fun startAt(widgetId: Int, playlist: List<T>, startIndex: Int): T? {
        appWidgetId = widgetId
        items = playlist
        index = startIndex
        return current.also { if (it == null) clear() }
    }

    /** Passe au fichier suivant ; renvoie `null` (et vide la file) en fin de liste. */
    fun next(): T? {
        if (!isActive) return null
        index++
        return current.also { if (it == null) clear() }
    }

    fun clear() {
        appWidgetId = null
        items = emptyList()
        index = -1
    }
}
