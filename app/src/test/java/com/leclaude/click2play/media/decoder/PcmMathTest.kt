package com.leclaude.click2play.media.decoder

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class PcmMathTest {
    private val rate = 1_000 // 1 trame = 1 ms, pour des calculs lisibles

    @Test
    fun `buffer entirely inside the range is kept whole`() {
        assertThat(PcmMath.framesToKeep(100_000, 50, rate, 0, 1_000_000)).isEqualTo(0 until 50)
    }

    @Test
    fun `buffer crossing the start is cut at the start`() {
        // Tampon de 100 ms à 100 ms ; début à 130 ms → on garde à partir de la trame 30.
        assertThat(PcmMath.framesToKeep(100_000, 100, rate, 130_000, 1_000_000)).isEqualTo(30 until 100)
    }

    @Test
    fun `buffer crossing the end is cut at the end`() {
        assertThat(PcmMath.framesToKeep(100_000, 100, rate, 0, 150_000)).isEqualTo(0 until 50)
    }

    @Test
    fun `buffer outside the range keeps nothing`() {
        assertThat(PcmMath.framesToKeep(0, 100, rate, 200_000, 300_000).isEmpty()).isTrue()
        assertThat(PcmMath.framesToKeep(400_000, 100, rate, 200_000, 300_000).isEmpty()).isTrue()
    }

    @Test
    fun `without an end every frame is kept, at real sample rates`() {
        for (sampleRate in listOf(8_000, 44_100, 48_000)) {
            assertThat(PcmMath.framesToKeep(0, 1_024, sampleRate, 0, Long.MAX_VALUE)).isEqualTo(0 until 1_024)
            assertThat(PcmMath.framesToKeep(3_600_000_000, 1_024, sampleRate, 0, Long.MAX_VALUE))
                .isEqualTo(0 until 1_024)
        }
    }

    @Test
    fun `float samples are clipped to 16 bits`() {
        assertThat(PcmMath.floatToPcm16(0f)).isEqualTo(0.toShort())
        assertThat(PcmMath.floatToPcm16(1f)).isEqualTo(Short.MAX_VALUE)
        assertThat(PcmMath.floatToPcm16(2f)).isEqualTo(Short.MAX_VALUE)
        assertThat(PcmMath.floatToPcm16(-2f)).isEqualTo((-Short.MAX_VALUE).toShort())
    }

    @Test
    fun `frame index converts to microseconds`() {
        assertThat(PcmMath.frameToUs(44_100, 44_100)).isEqualTo(1_000_000)
    }
}
