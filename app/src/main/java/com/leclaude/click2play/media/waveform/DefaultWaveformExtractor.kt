package com.leclaude.click2play.media.waveform

import com.leclaude.click2play.core.di.DefaultDispatcher
import com.leclaude.click2play.domain.audio.WaveformExtractor
import com.leclaude.click2play.media.decoder.PcmDecoder
import com.leclaude.click2play.media.decoder.PcmFormat
import com.leclaude.click2play.media.decoder.PcmMath
import com.leclaude.click2play.media.decoder.PcmSink
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.File

/**
 * [WaveformExtractor] fondé sur [PcmDecoder] : garde le pic de chaque colonne.
 */
class DefaultWaveformExtractor
constructor(
    private val decoder: PcmDecoder,
    @DefaultDispatcher private val dispatcher: CoroutineDispatcher,
) : WaveformExtractor {
    override suspend fun extract(file: File, durationMs: Long, bucketCount: Int): FloatArray = withContext(dispatcher) {
        val context = currentCoroutineContext()
        var accumulator: PeakAccumulator? = null
        var channels = 1
        decoder.decode(
            file = file,
            sink = object : PcmSink {
                override fun onFormat(format: PcmFormat) {
                    channels = format.channelCount
                    val totalFrames = durationMs * format.sampleRate / PcmMath.MS_PER_SECOND
                    accumulator = PeakAccumulator(bucketCount, totalFrames)
                }

                override fun onPcm(data: ByteArray, length: Int) {
                    accumulator?.add(data, length, channels)
                }
            },
            isActive = { context.isActive },
        )
        accumulator?.result() ?: FloatArray(bucketCount)
    }
}
