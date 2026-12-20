package com.leclaude.click2play.domain.model

/** Icône affichée par un widget. */
sealed interface WidgetIcon {
    /** Icône de l'application, fournie par les ressources. */
    data object AppIcon : WidgetIcon

    /**
     * Image importée par l'utilisateur.
     *
     * @property fileName nom du fichier image dans le stockage privé.
     */
    data class Custom(
        val fileName: String,
    ) : WidgetIcon
}

/** Forme du fond d'un widget. */
enum class WidgetShape {
    /** Carré aux coins arrondis, qui occupe toute la place du widget. */
    ROUNDED_SQUARE,

    /** Cercle inscrit dans la place du widget. */
    CIRCLE,
}

/**
 * Configuration complète d'un widget posé sur l'écran d'accueil.
 *
 * @property appWidgetId identifiant attribué par Android au widget.
 * @property name nom choisi par l'utilisateur ; facultatif (chaîne vide).
 *  Affiché sur le widget si la place le permet.
 * @property icon icône affichée.
 * @property backgroundColorArgb couleur de fond au format ARGB.
 * @property shape forme du fond.
 * @property playlist fichiers lus à la suite lors d'un appui, dans l'ordre.
 *  Un même fichier peut apparaître plusieurs fois.
 */
data class WidgetSettings(
    val appWidgetId: Int,
    val name: String,
    val icon: WidgetIcon,
    val backgroundColorArgb: Int,
    val shape: WidgetShape,
    val playlist: List<AudioClip>,
) {
    /** Nom à afficher dans l'application : le nom, ou à défaut celui du premier fichier. */
    val displayName: String get() = WidgetNaming.displayName(name, playlist.firstOrNull()?.displayName)
}

/**
 * Résumé d'un widget pour les listes (sans le détail de la playlist).
 *
 * @property firstClipName nom du premier fichier de la playlist, s'il y en a un.
 */
data class WidgetSummary(
    val appWidgetId: Int,
    val name: String,
    val icon: WidgetIcon,
    val backgroundColorArgb: Int,
    val shape: WidgetShape,
    val clipCount: Int,
    val firstClipName: String?,
) {
    val displayName: String get() = WidgetNaming.displayName(name, firstClipName)
}

/** Règle de nommage des widgets sans nom. */
object WidgetNaming {
    /** Le nom s'il n'est pas vide, sinon le nom du premier fichier (ou une chaîne vide). */
    fun displayName(
        name: String,
        firstClipName: String?,
    ): String = name.trim().ifEmpty { firstClipName.orEmpty() }
}
