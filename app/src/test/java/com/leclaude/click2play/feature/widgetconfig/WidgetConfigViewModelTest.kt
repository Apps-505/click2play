package com.leclaude.click2play.feature.widgetconfig

import android.appwidget.AppWidgetManager
import androidx.lifecycle.SavedStateHandle
import com.google.common.truth.Truth.assertThat
import com.leclaude.click2play.domain.model.WidgetIcon
import com.leclaude.click2play.domain.model.WidgetSettings
import com.leclaude.click2play.domain.repository.WidgetRefresher
import com.leclaude.click2play.testing.FakeAudioLibraryRepository
import com.leclaude.click2play.testing.FakeWidgetRepository
import com.leclaude.click2play.testing.MainDispatcherRule
import com.leclaude.click2play.testing.clip
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

class WidgetConfigViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private object NoRefresh : WidgetRefresher {
        override suspend fun refresh(appWidgetId: Int) = Unit

        override fun activeWidgetIds(): List<Int> = emptyList()
    }

    private val clips = listOf(clip(1), clip(2))

    private fun TestScope.viewModel(vararg settings: WidgetSettings) = WidgetConfigViewModel(
        SavedStateHandle(mapOf(AppWidgetManager.EXTRA_APPWIDGET_ID to WIDGET)),
        FakeWidgetRepository(*settings),
        FakeAudioLibraryRepository(clips),
        NoRefresh,
        backgroundScope,
    )

    private val WidgetConfigViewModel.hasChanges get() = state.value.hasChanges

    @Test
    fun `a new widget has no change until something is set`() = runTest {
        val viewModel = viewModel()
        assertThat(viewModel.hasChanges).isFalse()
        viewModel.onAddClips(clips)
        assertThat(viewModel.hasChanges).isTrue()
    }

    @Test
    fun `undoing a change by hand leaves nothing to lose`() = runTest {
        val viewModel = viewModel(WidgetSettings(WIDGET, "Jingles", WidgetIcon.AppIcon, 1, clips))
        assertThat(viewModel.hasChanges).isFalse()

        viewModel.onNameChange("Buzzers")
        assertThat(viewModel.hasChanges).isTrue()
        viewModel.onNameChange("Jingles ")
        assertThat(viewModel.hasChanges).isFalse()

        viewModel.onColorChange(2)
        assertThat(viewModel.hasChanges).isTrue()
        viewModel.onColorChange(1)
        assertThat(viewModel.hasChanges).isFalse()
    }

    @Test
    fun `an emoji replaces the symbol and is a change`() = runTest {
        val viewModel = viewModel(WidgetSettings(WIDGET, "", WidgetIcon.AppIcon, 1, clips))
        viewModel.onEmojiSelected("bell")
        assertThat(viewModel.state.value.icon).isEqualTo(WidgetIcon.Emoji("bell"))
        assertThat(viewModel.hasChanges).isTrue()

        viewModel.onUseAppIcon()
        assertThat(viewModel.hasChanges).isFalse()
    }

    @Test
    fun `reordering the files is a change`() = runTest {
        val viewModel = viewModel(WidgetSettings(WIDGET, "", WidgetIcon.AppIcon, 1, clips))
        val (first, second) = viewModel.state.value.playlist.map { it.key }
        viewModel.onMoveEntry(first, second)
        assertThat(viewModel.hasChanges).isTrue()
    }

    private companion object {
        const val WIDGET = 7
    }
}
