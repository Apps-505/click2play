package com.leclaude.click2play.media.playback

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class PlaybackQueueTest {

    private val queue = PlaybackQueue<String>()

    @Test
    fun `plays the whole list in order then stops`() {
        assertThat(queue.start(1, listOf("a", "b", "c"))).isEqualTo("a")
        assertThat(queue.next()).isEqualTo("b")
        assertThat(queue.next()).isEqualTo("c")
        assertThat(queue.next()).isNull()
        assertThat(queue.isActive).isFalse()
        assertThat(queue.appWidgetId).isNull()
    }

    @Test
    fun `duplicates are played each time`() {
        queue.start(1, listOf("a", "a"))
        assertThat(queue.next()).isEqualTo("a")
        assertThat(queue.next()).isNull()
    }

    @Test
    fun `pressing the same widget again restarts from the first file`() {
        queue.start(1, listOf("a", "b", "c"))
        queue.next()
        assertThat(queue.start(1, listOf("a", "b", "c"))).isEqualTo("a")
    }

    @Test
    fun `pressing another widget replaces the queue`() {
        queue.start(1, listOf("a", "b"))
        assertThat(queue.start(2, listOf("x"))).isEqualTo("x")
        assertThat(queue.appWidgetId).isEqualTo(2)
        assertThat(queue.next()).isNull()
    }

    @Test
    fun `empty playlist does not start`() {
        assertThat(queue.start(1, emptyList())).isNull()
        assertThat(queue.isActive).isFalse()
    }

    @Test
    fun `can start in the middle of the list`() {
        assertThat(queue.startAt(1, listOf("a", "b", "c"), startIndex = 2)).isEqualTo("c")
        assertThat(queue.index).isEqualTo(2)
        assertThat(queue.next()).isNull()
    }

    @Test
    fun `out of range start index does not start`() {
        assertThat(queue.startAt(1, listOf("a"), startIndex = 3)).isNull()
        assertThat(queue.isActive).isFalse()
    }
}
