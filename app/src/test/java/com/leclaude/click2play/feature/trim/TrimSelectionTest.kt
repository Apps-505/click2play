package com.leclaude.click2play.feature.trim

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class TrimSelectionTest {

    @Test
    fun `start cannot pass the end minus the minimum length`() {
        assertThat(TrimSelection.clampStart(950, endMs = 1_000)).isEqualTo(900)
        assertThat(TrimSelection.clampStart(-50, endMs = 1_000)).isEqualTo(0)
    }

    @Test
    fun `end cannot go before the start plus the minimum length nor past the duration`() {
        assertThat(TrimSelection.clampEnd(120, startMs = 100, durationMs = 5_000)).isEqualTo(200)
        assertThat(TrimSelection.clampEnd(9_000, startMs = 0, durationMs = 5_000)).isEqualTo(5_000)
    }

    @Test
    fun `fraction conversions are bounded`() {
        assertThat(TrimSelection.fractionToMs(0.5f, 2_000)).isEqualTo(1_000)
        assertThat(TrimSelection.fractionToMs(1.5f, 2_000)).isEqualTo(2_000)
        assertThat(TrimSelection.msToFraction(500, 2_000)).isEqualTo(0.25f)
        assertThat(TrimSelection.msToFraction(500, 0)).isEqualTo(0f)
    }
}
