// Coefficients de la formule de luminance WCAG 2.x et couleurs de palette :
// nommer chaque nombre nuirait à la lisibilité.
@file:Suppress("MagicNumber")

package com.leclaude.click2play.core.util

/**
 * Outils de couleur partagés par l'application et le widget.
 */
object ColorUtils {
    const val WHITE: Int = 0xFFFFFFFF.toInt()
    const val BLACK: Int = 0xFF000000.toInt()

    /** Luminance relative WCAG (0 = noir, 1 = blanc) d'une couleur ARGB. */
    fun relativeLuminance(argb: Int): Double {
        fun channel(c: Int): Double {
            val v = c / 255.0
            return if (v <= 0.03928) v / 12.92 else Math.pow((v + 0.055) / 1.055, 2.4)
        }
        val r = channel((argb shr 16) and 0xFF)
        val g = channel((argb shr 8) and 0xFF)
        val b = channel(argb and 0xFF)
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    /** Couleur de texte (noir ou blanc) la plus lisible sur le fond [backgroundArgb]. */
    fun contentColorFor(backgroundArgb: Int): Int {
        val l = relativeLuminance(backgroundArgb)
        val contrastWithWhite = 1.05 / (l + 0.05)
        val contrastWithBlack = (l + 0.05) / 0.05
        return if (contrastWithWhite >= contrastWithBlack) WHITE else BLACK
    }

    /**
     * Couleur du cercle de progression posé sur [backgrounds], les couleurs qu'il recouvre : blanc s'il se voit
     * assez presque partout, sinon la plus visible des deux.
     */
    fun circleColorFor(backgrounds: List<Int>): Int {
        val luminances = backgrounds.map(::relativeLuminance)

        // Contraste atteint sur 90 % du cercle : un petit détail ne décide pas de tout.
        fun worstContrast(contrast: (Double) -> Double) = luminances.map(contrast).sorted()[backgrounds.size / 10]
        val white = worstContrast { 1.05 / (it + 0.05) }
        val black = worstContrast { (it + 0.05) / 0.05 }
        return if (white >= MIN_GRAPHIC_CONTRAST || white >= black) WHITE else BLACK
    }

    /** Contraste minimal d'un élément graphique avec son fond (WCAG 2.x, critère 1.4.11). */
    private const val MIN_GRAPHIC_CONTRAST = 3.0

    /** Couleurs de fond proposées par défaut. */
    val PALETTE: List<Int> =
        listOf(
            0xFF1E88E5,
            0xFF3949AB,
            0xFF8E24AA,
            0xFFD81B60,
            0xFFE53935,
            0xFFF4511E,
            0xFFFB8C00,
            0xFFFDD835,
            0xFF7CB342,
            0xFF43A047,
            0xFF00897B,
            0xFF00ACC1,
            0xFF6D4C41,
            0xFF546E7A,
            0xFF212121,
            0xFFFFFFFF,
        ).map { it.toInt() }

    /** Couleur d'un nouveau widget : bleu-violet, accordé au logo (ADR 0014). */
    val DEFAULT_BACKGROUND: Int = 0xFF3949AB.toInt()
}
