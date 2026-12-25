package com.leclaude.click2play.media.playback

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class SmoothPositionTest {
    private val position = SmoothPosition()

    @Test
    fun `a player moving by leaps gives a steady position`() {
        val shown = (0L..5_000L step 50).map { now -> position.next(now, measuredMs = now / 250 * 250) }
        val moves = shown.zipWithNext { before, after -> after - before }
        assertThat(moves.min()).isAtLeast(30)
        assertThat(moves.max()).isAtMost(70)
        assertThat(shown.last()).isIn(4_800L..5_000L)
    }

    @Test
    fun `a skipped file is caught up at once`() {
        position.next(0, 0)
        assertThat(position.next(50, 5_000)).isEqualTo(5_000)
    }

    @Test
    fun `the position never goes back`() {
        position.next(0, 5_000)
        assertThat(position.next(50, 1_000)).isAtLeast(5_000)
    }

    @Test
    fun `time spent without sound does not count`() {
        position.next(0, 0)
        position.next(50, 50)
        position.hold()
        assertThat(position.next(10_050, 50)).isEqualTo(50)
    }
}
