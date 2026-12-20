package com.leclaude.click2play.media.waveform

import com.leclaude.click2play.media.decoder.PcmMath

/**
 * Répartit des échantillons PCM 16 bits dans [bucketCount] colonnes et garde
 * le pic d'amplitude de chacune (valeur normalisée entre 0 et 1).
 *
 * @param totalFrames nombre total de trames attendu (estimé à partir de la durée).
 */
class PeakAccumulator(
    private val bucketCount: Int,
    totalFrames: Long,
) {
    init {
        require(bucketCount > 0) { "bucketCount must be > 0" }
    }

    private val total = totalFrames.coerceAtLeast(1)
    private val peaks = IntArray(bucketCount)
    private var frameIndex = 0L

    /** Ajoute des trames PCM 16 bits petit-boutistes entrelacées. */
    fun add(
        data: ByteArray,
        length: Int,
        channelCount: Int,
    ) {
        val bytesPerSample = PcmMath.BYTES_PER_PCM16_SAMPLE
        val bytesPerFrame = channelCount * bytesPerSample
        var offset = 0
        while (offset + bytesPerFrame <= length) {
            var framePeak = 0
            for (c in 0 until channelCount) {
                val abs = kotlin.math.abs(PcmMath.readPcm16Le(data, offset + c * bytesPerSample))
                if (abs > framePeak) framePeak = abs
            }
            val bucket = ((frameIndex * bucketCount) / total).toInt().coerceAtMost(bucketCount - 1)
            if (framePeak > peaks[bucket]) peaks[bucket] = framePeak
            frameIndex++
            offset += bytesPerFrame
        }
    }

    /** Pics normalisés entre 0 et 1. */
    fun result(): FloatArray = FloatArray(bucketCount) { i -> (peaks[i] / PcmMath.PCM16_FULL_SCALE).coerceIn(0f, 1f) }
}
