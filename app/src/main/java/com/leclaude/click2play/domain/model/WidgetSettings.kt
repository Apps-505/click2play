package com.leclaude.click2play.domain.model

/** Icône affichée par un widget. */
sealed interface WidgetIcon {
    /** Symbole de lecture ▶, fourni par les ressources (distinct du logo de l'application). */
    data object AppIcon : WidgetIcon

    /**
     * Emoji fourni par l'application, posé sur la couleur de fond.
     *
     * @property id identifiant dans le catalogue ; il ne change jamais.
     */
    data class Emoji(val id: String) : WidgetIcon

    /**
     * Image importée par l'utilisateur.
     *
     * @property fileName nom du fichier image dans le stockage privé.
     */
    data class Custom(val fileName: String) : WidgetIcon
}

/**
 * Configuration complète d'un widget posé sur l'écran d'accueil.
 *
 * @property appWidgetId identifiant attribué par Android au widget.
 * @property name nom choisi par l'utilisateur ; facultatif (chaîne vide).
 *  Affiché sur le widget si la place le permet.
 * @property icon icône affichée.
 * @property backgroundColorArgb couleur de fond au format ARGB.
 * @property playlist fichiers lus à la suite lors d'un appui, dans l'ordre.
 *  Un même fichier peut apparaître plusieurs fois.
 */
data class WidgetSettings(
    val appWidgetId: Int,
    val name: String,
    val icon: WidgetIcon,
    val backgroundColorArgb: Int,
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
    val clipCount: Int,
    val firstClipName: String?,
) {
    val displayName: String get() = WidgetNaming.displayName(name, firstClipName)
}

/** Règle de nommage des widgets sans nom. */
object WidgetNaming {
    /** Le nom s'il n'est pas vide, sinon le nom du premier fichier (ou une chaîne vide). */
    fun displayName(name: String, firstClipName: String?): String = name.trim().ifEmpty { firstClipName.orEmpty() }
}
