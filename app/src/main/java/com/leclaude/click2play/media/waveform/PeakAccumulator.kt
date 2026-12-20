package com.leclaude.click2play.media.waveform

/**
 * Répartit des échantillons PCM 16 bits dans [bucketCount] colonnes et garde
 * le pic d'amplitude de chacune (valeur normalisée entre 0 et 1).
 *
 * @param totalFrames nombre total de trames attendu (estimé à partir de la durée).
 */
class PeakAccumulator(private val bucketCount: Int, totalFrames: Long) {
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
        val bytesPerFrame = channelCount * 2
        var offset = 0
        while (offset + bytesPerFrame <= length) {
            var framePeak = 0
            for (c in 0 until channelCount) {
                val lo = data[offset + c * 2].toInt() and 0xFF
                val hi = data[offset + c * 2 + 1].toInt()
                val sample = (hi shl 8) or lo
                val abs = if (sample < 0) -sample else sample
                if (abs > framePeak) framePeak = abs
            }
            val bucket = ((frameIndex * bucketCount) / total).toInt().coerceAtMost(bucketCount - 1)
            if (framePeak > peaks[bucket]) peaks[bucket] = framePeak
            frameIndex++
            offset += bytesPerFrame
        }
    }

    /** Pics normalisés entre 0 et 1. */
    fun result(): FloatArray = FloatArray(bucketCount) { i -> (peaks[i] / 32768f).coerceIn(0f, 1f) }
}
