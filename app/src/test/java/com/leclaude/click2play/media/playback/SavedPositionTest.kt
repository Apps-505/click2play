package com.leclaude.click2play.media.playback

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class SavedPositionTest {
    private val saved = SavedPosition(clipIds = listOf(1, 2, 3), TrackPosition(index = 1, positionMs = 4_200))

    @Test
    fun `position applies when the playlist is unchanged`() {
        assertThat(saved.applicableTo(listOf(1, 2, 3))).isEqualTo(saved)
    }

    @Test
    fun `position is dropped when the playlist changed`() {
        assertThat(saved.applicableTo(listOf(1, 3, 2))).isNull()
        assertThat(saved.applicableTo(listOf(1, 2))).isNull()
    }

    @Test
    fun `memory keeps one position per widget`() {
        val memory = PlaybackMemory()
        memory.save(1, saved)
        memory.save(2, saved.copy(position = TrackPosition(index = 0, positionMs = 0)))
        memory.clear(2)
        assertThat(memory.get(1)).isEqualTo(saved)
        assertThat(memory.get(2)).isNull()
    }
}
