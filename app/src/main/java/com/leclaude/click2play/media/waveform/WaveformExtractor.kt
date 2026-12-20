package com.leclaude.click2play.media.waveform

import com.leclaude.click2play.core.di.DefaultDispatcher
import com.leclaude.click2play.media.decoder.PcmDecoder
import com.leclaude.click2play.media.decoder.PcmFormat
import com.leclaude.click2play.media.decoder.PcmMath
import com.leclaude.click2play.media.decoder.PcmSink
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Calcule la forme d'onde d'un fichier audio (pics d'amplitude par colonne).
 */
@Singleton
class WaveformExtractor
    @Inject
    constructor(
        private val decoder: PcmDecoder,
        @DefaultDispatcher private val dispatcher: CoroutineDispatcher,
    ) {
        /**
         * @param durationMs durée connue du fichier, pour répartir les trames.
         * @param bucketCount nombre de colonnes de la forme d'onde.
         * @return pics normalisés entre 0 et 1.
         */
        suspend fun extract(
            file: File,
            durationMs: Long,
            bucketCount: Int = DEFAULT_BUCKETS,
        ): FloatArray =
            withContext(dispatcher) {
                val context = currentCoroutineContext()
                var accumulator: PeakAccumulator? = null
                var channels = 1
                decoder.decode(
                    file = file,
                    sink =
                        object : PcmSink {
                            override fun onFormat(format: PcmFormat) {
                                channels = format.channelCount
                                val totalFrames = durationMs * format.sampleRate / PcmMath.MS_PER_SECOND
                                accumulator = PeakAccumulator(bucketCount, totalFrames)
                            }

                            override fun onPcm(
                                data: ByteArray,
                                length: Int,
                            ) {
                                accumulator?.add(data, length, channels)
                            }
                        },
                    isActive = { context.isActive },
                )
                accumulator?.result() ?: FloatArray(bucketCount)
            }

        companion object {
            const val DEFAULT_BUCKETS = 400
        }
    }
