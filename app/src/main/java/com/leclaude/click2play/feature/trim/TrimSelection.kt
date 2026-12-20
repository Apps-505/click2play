package com.leclaude.click2play.feature.trim

/**
 * Règles de la sélection de découpage (fonctions pures, testées unitairement).
 */
object TrimSelection {
    /** Durée minimale d'un extrait. */
    const val MIN_SELECTION_MS = 100L

    fun clampStart(
        startMs: Long,
        endMs: Long,
    ): Long = startMs.coerceIn(0L, (endMs - MIN_SELECTION_MS).coerceAtLeast(0L))

    fun clampEnd(
        endMs: Long,
        startMs: Long,
        durationMs: Long,
    ): Long = endMs.coerceIn(minOf(startMs + MIN_SELECTION_MS, durationMs), durationMs)

    /** Convertit une position horizontale (0..1) en millisecondes. */
    fun fractionToMs(
        fraction: Float,
        durationMs: Long,
    ): Long = (fraction.coerceIn(0f, 1f) * durationMs).toLong()

    fun msToFraction(
        ms: Long,
        durationMs: Long,
    ): Float = if (durationMs <= 0) 0f else (ms.toFloat() / durationMs).coerceIn(0f, 1f)
}
