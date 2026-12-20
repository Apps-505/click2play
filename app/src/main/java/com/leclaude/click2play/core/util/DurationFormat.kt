package com.leclaude.click2play.core.util

import java.util.Locale

/**
 * Formatage des durées pour l'affichage.
 */
object DurationFormat {

    /** « m:ss » (ex. 3:07), ou « h:mm:ss » au-delà d'une heure. */
    fun short(durationMs: Long): String {
        val totalSeconds = (durationMs.coerceAtLeast(0) / 1000)
        val h = totalSeconds / 3600
        val m = (totalSeconds % 3600) / 60
        val s = totalSeconds % 60
        return if (h > 0) {
            String.format(Locale.ROOT, "%d:%02d:%02d", h, m, s)
        } else {
            String.format(Locale.ROOT, "%d:%02d", m, s)
        }
    }

    /** « m:ss.d » (ex. 0:03.5) : précision au dixième, pour le découpage. */
    fun precise(durationMs: Long): String {
        val ms = durationMs.coerceAtLeast(0)
        val m = ms / 60_000
        val s = (ms % 60_000) / 1000
        val tenths = (ms % 1000) / 100
        return String.format(Locale.ROOT, "%d:%02d.%d", m, s, tenths)
    }
}
