package com.leclaude.click2play.media.decoder

import kotlin.math.ceil
import kotlin.math.floor

/**
 * Calculs purs sur le PCM, isolés d'Android pour être testés unitairement.
 */
object PcmMath {
    private const val US_PER_SECOND = 1_000_000.0

    /** Microsecondes par milliseconde. */
    const val US_PER_MS = 1_000L

    /** Millisecondes par seconde. */
    const val MS_PER_SECOND = 1_000L

    /** Taille d'un échantillon PCM 16 bits. */
    const val BYTES_PER_PCM16_SAMPLE = 2

    /** Taille d'un échantillon PCM flottant (32 bits). */
    const val BYTES_PER_FLOAT_SAMPLE = 4

    /** Amplitude maximale d'un échantillon 16 bits, pour normaliser entre 0 et 1. */
    const val PCM16_FULL_SCALE = 32_768f

    private const val BYTE_MASK = 0xFF
    private const val BITS_PER_BYTE = 8

    /**
     * Trames d'un tampon décodé à conserver pour la plage [startUs, endUs[.
     *
     * @param bufferPtsUs horodatage de la première trame du tampon.
     * @param frameCount nombre de trames dans le tampon.
     * @param endUs fin exclue ; `Long.MAX_VALUE` pour tout garder (calcul en `Double` : pas de débordement).
     * @return indices [first, last[ des trames à garder (vide si aucune).
     */
    fun framesToKeep(bufferPtsUs: Long, frameCount: Int, sampleRate: Int, startUs: Long, endUs: Long): IntRange {
        val first =
            ceil((startUs - bufferPtsUs).toDouble() * sampleRate / US_PER_SECOND)
                .toLong()
                .coerceIn(0L, frameCount.toLong())
                .toInt()
        val endExclusive =
            floor((endUs - bufferPtsUs).toDouble() * sampleRate / US_PER_SECOND)
                .toLong()
                .coerceIn(0L, frameCount.toLong())
                .toInt()
        return if (endExclusive <= first) IntRange.EMPTY else first until endExclusive
    }

    /** Convertit un échantillon flottant [-1, 1] en PCM 16 bits signé (avec écrêtage). */
    fun floatToPcm16(sample: Float): Short {
        val clamped = sample.coerceIn(-1f, 1f)
        return (clamped * Short.MAX_VALUE).toInt().toShort()
    }

    /** Horodatage (µs) de la trame [frameIndex] à la fréquence [sampleRate]. */
    fun frameToUs(frameIndex: Long, sampleRate: Int): Long = (frameIndex * US_PER_SECOND / sampleRate).toLong()

    /**
     * Écrit [sample] en petit-boutiste dans [out] à partir de [offset].
     *
     * @return l'indice qui suit les deux octets écrits.
     */
    fun writePcm16Le(sample: Short, out: ByteArray, offset: Int): Int {
        val s = sample.toInt()
        out[offset] = (s and BYTE_MASK).toByte()
        out[offset + 1] = ((s shr BITS_PER_BYTE) and BYTE_MASK).toByte()
        return offset + BYTES_PER_PCM16_SAMPLE
    }

    /** Lit un échantillon 16 bits signé petit-boutiste dans [data] à [offset]. */
    fun readPcm16Le(data: ByteArray, offset: Int): Int {
        val lo = data[offset].toInt() and BYTE_MASK
        val hi = data[offset + 1].toInt()
        return (hi shl BITS_PER_BYTE) or lo
    }
}
