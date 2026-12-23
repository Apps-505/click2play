package com.leclaude.click2play.testing

import com.leclaude.click2play.domain.audio.WaveformExtractor
import java.io.File

/** Forme d'onde fixe pour les tests de ViewModel, ou [error] pour simuler un fichier illisible. */
class FakeWaveformExtractor(private val error: Exception? = null) : WaveformExtractor {
    val peaks = floatArrayOf(0f, 1f)

    override suspend fun extract(file: File, durationMs: Long, bucketCount: Int): FloatArray {
        error?.let { throw it }
        return peaks
    }
}
