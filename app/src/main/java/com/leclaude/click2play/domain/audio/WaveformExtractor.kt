package com.leclaude.click2play.domain.audio

import java.io.File

/**
 * Calcule la forme d'onde d'un fichier audio (pics d'amplitude par colonne).
 *
 * Interface du domaine : les ViewModels n'ont pas à connaître le décodeur d'Android.
 */
interface WaveformExtractor {
    /**
     * @param durationMs durée connue du fichier, pour répartir les trames.
     * @param bucketCount nombre de colonnes de la forme d'onde.
     * @return pics normalisés entre 0 et 1.
     */
    suspend fun extract(file: File, durationMs: Long, bucketCount: Int = DEFAULT_BUCKETS): FloatArray

    companion object {
        const val DEFAULT_BUCKETS = 400
    }
}
