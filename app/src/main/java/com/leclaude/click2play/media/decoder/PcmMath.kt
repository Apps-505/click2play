package com.leclaude.click2play.media.decoder

import kotlin.math.ceil
import kotlin.math.floor

/**
 * Calculs purs sur le PCM, isolés d'Android pour être testés unitairement.
 */
object PcmMath {
    private const val US_PER_SECOND = 1_000_000.0

    /**
     * Trames d'un tampon décodé à conserver pour la plage [startUs, endUs[.
     *
     * @param bufferPtsUs horodatage de la première trame du tampon.
     * @param frameCount nombre de trames dans le tampon.
     * @return indices [first, last[ des trames à garder (vide si aucune).
     */
    fun framesToKeep(
        bufferPtsUs: Long,
        frameCount: Int,
        sampleRate: Int,
        startUs: Long,
        endUs: Long,
    ): IntRange {
        val first =
            ceil((startUs - bufferPtsUs) * sampleRate / US_PER_SECOND).toLong()
                .coerceIn(0L, frameCount.toLong()).toInt()
        val endExclusive =
            floor((endUs - bufferPtsUs) * sampleRate / US_PER_SECOND).toLong()
                .coerceIn(0L, frameCount.toLong()).toInt()
        return if (endExclusive <= first) IntRange.EMPTY else first until endExclusive
    }

    /** Convertit un échantillon flottant [-1, 1] en PCM 16 bits signé (avec écrêtage). */
    fun floatToPcm16(sample: Float): Short {
        val clamped = sample.coerceIn(-1f, 1f)
        return (clamped * Short.MAX_VALUE).toInt().toShort()
    }

    /** Horodatage (µs) de la trame [frameIndex] à la fréquence [sampleRate]. */
    fun frameToUs(
        frameIndex: Long,
        sampleRate: Int,
    ): Long = (frameIndex * US_PER_SECOND / sampleRate).toLong()
}
