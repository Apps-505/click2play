package com.leclaude.click2play.media.playback

import com.google.common.truth.Truth.assertThat
import com.leclaude.click2play.domain.repository.WidgetRefresher
import com.leclaude.click2play.testing.clip
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class ProgressReporterTest {
    private class FakeRefresher(private val failing: Boolean = false) : WidgetRefresher {
        val refreshed = mutableListOf<Int>()

        override suspend fun refresh(appWidgetId: Int) {
            refreshed += appWidgetId
            if (failing) throw IOException("test")
        }

        override fun activeWidgetIds(): List<Int> = emptyList()
    }

    private val playlist = listOf(clip(1, durationMs = 36_000))
    private val store = WidgetProgressStore()
    private val refresher = FakeRefresher()

    private fun TestScope.reporter(refresher: WidgetRefresher = this@ProgressReporterTest.refresher) =
        ProgressReporter(store, refresher, backgroundScope)

    @Test
    fun `the widget is redrawn only when the circle changes`() = runTest {
        val reporter = reporter()
        reporter.report(WIDGET, playlist, TrackPosition(0, 0), isPlaying = true)
        reporter.report(WIDGET, playlist, TrackPosition(0, 20), isPlaying = true)
        reporter.report(WIDGET, playlist, TrackPosition(0, 50), isPlaying = true)
        runCurrent()
        assertThat(refresher.refreshed).hasSize(2)
        assertThat(store[WIDGET]?.step).isEqualTo(1)
    }

    @Test
    fun `the full circle disappears after the hold`() = runTest {
        reporter().complete(WIDGET, playlist)
        advanceTimeBy(ProgressReporter.COMPLETE_HOLD_MS)
        assertThat(store[WIDGET]?.step).isEqualTo(WidgetProgress.STEPS)
        runCurrent()
        assertThat(store[WIDGET]).isNull()
        assertThat(refresher.refreshed).hasSize(2)
    }

    @Test
    fun `a playback restarted during the hold keeps its circle`() = runTest {
        val reporter = reporter()
        reporter.complete(WIDGET, playlist)
        advanceTimeBy(500)
        reporter.report(WIDGET, playlist, TrackPosition(0, 0), isPlaying = true)
        advanceTimeBy(ProgressReporter.COMPLETE_HOLD_MS)
        assertThat(store[WIDGET]?.step).isEqualTo(0)
    }

    @Test
    fun `clearing one widget leaves the others`() = runTest {
        val reporter = reporter()
        reporter.report(WIDGET, playlist, TrackPosition(0, 0), isPlaying = false)
        reporter.report(OTHER_WIDGET, playlist, TrackPosition(0, 0), isPlaying = true)
        reporter.clear(WIDGET)
        assertThat(store.progresses.value.keys).containsExactly(OTHER_WIDGET)
    }

    @Test
    fun `a failing redraw does not stop the next ones`() = runTest {
        val failing = FakeRefresher(failing = true)
        val reporter = reporter(failing)
        reporter.report(WIDGET, playlist, TrackPosition(0, 0), isPlaying = true)
        reporter.report(WIDGET, playlist, TrackPosition(0, 18_000), isPlaying = true)
        runCurrent()
        assertThat(failing.refreshed).hasSize(2)
    }

    private companion object {
        const val WIDGET = 7
        const val OTHER_WIDGET = 8
    }
}
