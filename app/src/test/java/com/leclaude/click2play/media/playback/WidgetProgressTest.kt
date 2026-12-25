package com.leclaude.click2play.media.playback

import com.google.common.truth.Truth.assertThat
import com.leclaude.click2play.testing.clip
import org.junit.Test

class WidgetProgressTest {
    private val playlist = listOf(clip(1, durationMs = 1_000), clip(2, durationMs = 3_000))

    private fun stepAt(index: Int, positionMs: Int) =
        WidgetProgress.at(playlist, TrackPosition(index, positionMs), isPlaying = true).step

    @Test
    fun `progress covers the whole playlist`() {
        assertThat(stepAt(index = 0, positionMs = 0)).isEqualTo(0)
        assertThat(stepAt(index = 0, positionMs = 1_000)).isEqualTo(WidgetProgress.STEPS / 4)
        assertThat(stepAt(index = 1, positionMs = 0)).isEqualTo(WidgetProgress.STEPS / 4)
        assertThat(stepAt(index = 1, positionMs = 1_000)).isEqualTo(WidgetProgress.STEPS / 2)
        assertThat(stepAt(index = 1, positionMs = 3_000)).isEqualTo(WidgetProgress.STEPS)
    }

    @Test
    fun `a position beyond the recorded duration does not spill over the next file`() {
        assertThat(stepAt(index = 0, positionMs = 1_500)).isEqualTo(WidgetProgress.STEPS / 4)
        assertThat(stepAt(index = 0, positionMs = -1)).isEqualTo(0)
    }

    @Test
    fun `a real duration different from the recorded one leaves no jump between files`() {
        fun step(positionMs: Int) =
            WidgetProgress.at(playlist, TrackPosition(0, positionMs, durationMs = 800), isPlaying = true).step
        assertThat(step(400)).isEqualTo(WidgetProgress.STEPS / 8)
        assertThat(step(800)).isEqualTo(stepAt(index = 1, positionMs = 0))
    }

    @Test
    fun `unknown durations give an empty circle`() {
        val unknown = listOf(clip(1, durationMs = 0))
        assertThat(WidgetProgress.at(unknown, TrackPosition(0, 500), isPlaying = true).step).isEqualTo(0)
    }

    @Test
    fun `the position is read once per step, between 50 and 500 ms`() {
        fun interval(durationMs: Long) = WidgetProgress.intervalMs(listOf(clip(1, durationMs = durationMs)))
        assertThat(interval(12_600)).isEqualTo(50)
        assertThat(interval(180_000)).isEqualTo(250)
        assertThat(interval(3_600_000)).isEqualTo(500)
        assertThat(interval(0)).isEqualTo(50)
    }

    @Test
    fun `a paused progress is dropped when the playlist changes`() {
        val paused = WidgetProgress.at(playlist, TrackPosition(0, 500), isPlaying = false)
        assertThat(paused.appliesTo(listOf(1, 2))).isTrue()
        assertThat(paused.appliesTo(listOf(2, 1))).isFalse()
        assertThat(paused.copy(isPlaying = true).appliesTo(listOf(2, 1))).isTrue()
    }
}
