package com.leclaude.click2play.media.waveform

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class PeakAccumulatorTest {
    /** PCM 16 bits petit-boutiste à partir d'échantillons. */
    private fun pcm(vararg samples: Int): ByteArray =
        ByteArray(samples.size * 2).also { out ->
            samples.forEachIndexed { i, s ->
                out[i * 2] = (s and 0xFF).toByte()
                out[i * 2 + 1] = ((s shr 8) and 0xFF).toByte()
            }
        }

    @Test
    fun `keeps the peak of each bucket`() {
        val acc = PeakAccumulator(bucketCount = 2, totalFrames = 4)
        val data = pcm(1000, -16384, 0, 8192)
        acc.add(data, data.size, channelCount = 1)

        val peaks = acc.result()
        assertThat(peaks[0]).isWithin(1e-4f).of(0.5f)
        assertThat(peaks[1]).isWithin(1e-4f).of(0.25f)
    }

    @Test
    fun `stereo uses the loudest channel`() {
        val acc = PeakAccumulator(bucketCount = 1, totalFrames = 1)
        val data = pcm(100, -32768)
        acc.add(data, data.size, channelCount = 2)
        assertThat(acc.result()[0]).isWithin(1e-4f).of(1f)
    }

    @Test
    fun `extra frames beyond the estimate go to the last bucket`() {
        val acc = PeakAccumulator(bucketCount = 2, totalFrames = 2)
        val data = pcm(0, 0, 0, 16384)
        acc.add(data, data.size, channelCount = 1)
        assertThat(acc.result()[1]).isWithin(1e-4f).of(0.5f)
    }
}
