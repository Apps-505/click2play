package com.leclaude.click2play.core.util

import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Formatage des durées pour l'affichage.
 */
object DurationFormat {
    private val MS_PER_SECOND = TimeUnit.SECONDS.toMillis(1)
    private val SECONDS_PER_MINUTE = TimeUnit.MINUTES.toSeconds(1)
    private val SECONDS_PER_HOUR = TimeUnit.HOURS.toSeconds(1)
    private const val MS_PER_TENTH = 100L

    /** « m:ss » (ex. 3:07), ou « h:mm:ss » au-delà d'une heure. */
    fun short(durationMs: Long): String {
        val totalSeconds = durationMs.coerceAtLeast(0) / MS_PER_SECOND
        val h = totalSeconds / SECONDS_PER_HOUR
        val m = (totalSeconds % SECONDS_PER_HOUR) / SECONDS_PER_MINUTE
        val s = totalSeconds % SECONDS_PER_MINUTE
        return if (h > 0) {
            String.format(Locale.ROOT, "%d:%02d:%02d", h, m, s)
        } else {
            String.format(Locale.ROOT, "%d:%02d", m, s)
        }
    }

    /** « m:ss.d » (ex. 0:03.5) : précision au dixième, pour le découpage. */
    fun precise(durationMs: Long): String {
        val ms = durationMs.coerceAtLeast(0)
        val totalSeconds = ms / MS_PER_SECOND
        val m = totalSeconds / SECONDS_PER_MINUTE
        val s = totalSeconds % SECONDS_PER_MINUTE
        val tenths = (ms % MS_PER_SECOND) / MS_PER_TENTH
        return String.format(Locale.ROOT, "%d:%02d.%d", m, s, tenths)
    }
}
