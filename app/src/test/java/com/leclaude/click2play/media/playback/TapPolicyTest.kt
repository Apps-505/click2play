package com.leclaude.click2play.media.playback

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class TapPolicyTest {

    private val policy = TapPolicy(doubleTapWindowMs = 400)

    @Test
    fun `single tap while playing pauses`() {
        assertThat(policy.onTap(1, nowMs = 1_000, isPlayingThisWidget = true)).isEqualTo(TapAction.PAUSE)
    }

    @Test
    fun `single tap while stopped resumes or starts`() {
        assertThat(policy.onTap(1, nowMs = 1_000, isPlayingThisWidget = false)).isEqualTo(TapAction.RESUME_OR_START)
    }

    @Test
    fun `two quick taps restart from the beginning`() {
        policy.onTap(1, nowMs = 1_000, isPlayingThisWidget = true)
        assertThat(policy.onTap(1, nowMs = 1_300, isPlayingThisWidget = false)).isEqualTo(TapAction.RESTART)
    }

    @Test
    fun `two slow taps are two single taps`() {
        policy.onTap(1, nowMs = 1_000, isPlayingThisWidget = true)
        assertThat(policy.onTap(1, nowMs = 1_500, isPlayingThisWidget = false)).isEqualTo(TapAction.RESUME_OR_START)
    }

    @Test
    fun `a third quick tap after a double tap is a single tap`() {
        policy.onTap(1, nowMs = 1_000, isPlayingThisWidget = true)
        policy.onTap(1, nowMs = 1_200, isPlayingThisWidget = false)
        assertThat(policy.onTap(1, nowMs = 1_400, isPlayingThisWidget = true)).isEqualTo(TapAction.PAUSE)
    }

    @Test
    fun `quick taps on two different widgets are not a double tap`() {
        policy.onTap(1, nowMs = 1_000, isPlayingThisWidget = false)
        assertThat(policy.onTap(2, nowMs = 1_100, isPlayingThisWidget = false)).isEqualTo(TapAction.RESUME_OR_START)
    }
}
