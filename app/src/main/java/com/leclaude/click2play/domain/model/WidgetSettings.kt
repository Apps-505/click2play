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
    data class Custom(val fileName: String) : WidgetIcon
}

/**
 * Configuration complète d'un widget posé sur l'écran d'accueil.
 *
 * @property appWidgetId identifiant attribué par Android au widget.
 * @property name nom choisi par l'utilisateur, affiché sous l'icône si la place le permet.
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
)

/**
 * Résumé d'un widget pour les listes (sans le détail de la playlist).
 */
data class WidgetSummary(
    val appWidgetId: Int,
    val name: String,
    val icon: WidgetIcon,
    val backgroundColorArgb: Int,
    val clipCount: Int,
)
