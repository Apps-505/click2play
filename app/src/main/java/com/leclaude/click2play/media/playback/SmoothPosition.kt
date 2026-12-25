package com.leclaude.click2play.media.playback

/**
 * Position qui avance avec l'horloge et rejoint peu à peu celle du lecteur.
 *
 * Selon l'appareil, le lecteur donne sa position par paliers (environ 250 ms sur l'émulateur) :
 * affichée telle quelle, elle ferait saccader le cercle.
 */
class SmoothPosition {
    private var valueMs: Double? = null
    private var lastMs: Long? = null

    /** Position à afficher à l'instant [nowMs], quand le lecteur en est à [measuredMs]. Ne recule jamais. */
    fun next(nowMs: Long, measuredMs: Long): Long {
        val previous = valueMs ?: measuredMs.toDouble()
        val elapsed = nowMs - (lastMs ?: nowMs)
        val expected = previous + elapsed
        val gap = measuredMs - expected
        val next =
            if (gap > JUMP_MS) {
                measuredMs.toDouble() // Fichier sauté : on rejoint tout de suite.
            } else {
                maxOf(previous, expected + gap * minOf(1.0, elapsed / CATCH_UP_MS))
            }
        valueMs = next
        lastMs = nowMs
        return next.toLong()
    }

    /** Le son n'avance plus : le temps qui passe avant le prochain relevé ne compte pas. */
    fun hold() {
        lastMs = null
    }

    private companion object {
        const val JUMP_MS = 1_000L
        const val CATCH_UP_MS = 1_000.0
    }
}
