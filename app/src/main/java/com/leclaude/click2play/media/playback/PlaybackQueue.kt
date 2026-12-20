package com.leclaude.click2play.media.playback

/**
 * File de lecture d'un widget : règles métier, sans dépendance Android.
 *
 * - Un appui lance la playlist du widget depuis le premier fichier.
 * - Un nouvel appui sur le même widget pendant la lecture reprend au début de la liste.
 * - Un appui sur un autre widget arrête la lecture en cours et lance la sienne.
 *
 * Ces trois cas se ramènent à : « tout appui remplace la file et repart du début ».
 */
class PlaybackQueue<T> {

    var appWidgetId: Int? = null
        private set

    private var items: List<T> = emptyList()
    private var index = -1

    /** Fichier en cours, ou `null` si la lecture est terminée ou arrêtée. */
    val current: T? get() = items.getOrNull(index)

    val isActive: Boolean get() = current != null

    /**
     * Remplace la file par la playlist de [widgetId] et se place sur le premier fichier.
     *
     * @return le premier fichier, ou `null` si la playlist est vide.
     */
    fun start(widgetId: Int, playlist: List<T>): T? {
        appWidgetId = widgetId
        items = playlist
        index = 0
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
