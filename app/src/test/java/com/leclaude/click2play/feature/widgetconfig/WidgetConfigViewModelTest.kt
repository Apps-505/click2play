package com.leclaude.click2play.feature.widgetconfig

import android.app.Application
import android.appwidget.AppWidgetManager
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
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
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class WidgetConfigViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val folder = TemporaryFolder()

    private object NoRefresh : WidgetRefresher {
        override suspend fun refresh(appWidgetId: Int) = Unit

        override fun activeWidgetIds(): List<Int> = emptyList()
    }

    private val clips = listOf(clip(1), clip(2))

    private val handle = SavedStateHandle(mapOf(AppWidgetManager.EXTRA_APPWIDGET_ID to WIDGET))
    private val library = FakeAudioLibraryRepository(clips)

    /** Deux appels dans un test : le second reprend l'état gardé par Android, comme après une fermeture. */
    private fun TestScope.viewModel(vararg settings: WidgetSettings) = WidgetConfigViewModel(
        handle,
        FakeWidgetRepository(*settings),
        library,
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
    fun `a failed import is reported and keeps the settings`() = runTest {
        val viewModel = viewModel()
        viewModel.onNameChange("Jingles")
        library.failing = true
        viewModel.eventFlow.test {
            viewModel.onImportAudio(listOf(Uri.EMPTY))
            assertThat(awaitItem()).isEqualTo(WidgetConfigEvent.ActionFailed)
        }
        assertThat(viewModel.state.value.isBusy).isFalse()
        assertThat(viewModel.state.value.name).isEqualTo("Jingles")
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

    @Test
    fun `unsaved settings come back after Android closes the app`() = runTest {
        val saved = WidgetSettings(WIDGET, "Jingles", WidgetIcon.AppIcon, 1, clips)
        viewModel(saved).apply {
            onNameChange("Buzzers ")
            onColorChange(2)
            onEmojiSelected("bell")
            onAddClips(listOf(clips.first()))
        }

        val state = viewModel(saved).state.value

        assertThat(state.name).isEqualTo("Buzzers ")
        assertThat(state.backgroundColorArgb).isEqualTo(2)
        assertThat(state.icon).isEqualTo(WidgetIcon.Emoji("bell"))
        assertThat(state.playlist.map { it.clip.id }).containsExactly(1L, 2L, 1L).inOrder()
        assertThat(state.playlist.map { it.key }).containsNoDuplicates()
        assertThat(state.isNew).isFalse()
        assertThat(state.hasChanges).isTrue()
    }

    @Test
    fun `a sound deleted meanwhile does not come back`() = runTest {
        viewModel().onAddClips(clips)
        library.delete(1)

        assertThat(viewModel().state.value.playlist.map { it.clip.id }).containsExactly(2L)
    }

    @Test
    fun `a removed icon does not come back`() = runTest {
        viewModel().apply {
            onEmojiSelected("bell")
            onUseAppIcon()
            onNameChange("Jingles")
        }

        val state = viewModel().state.value

        assertThat(state.icon).isEqualTo(WidgetIcon.AppIcon)
        assertThat(state.name).isEqualTo("Jingles")
    }

    @Test
    fun `an imported image comes back only if its file is still there`() = runTest {
        val image = WidgetIcon.Custom("photo.png")
        val widgets = FakeWidgetRepository().apply { iconsDir = folder.root }

        fun open() = WidgetConfigViewModel(handle, widgets, library, NoRefresh, backgroundScope)
        SavedWidgetDraft(handle).write(WidgetConfigDraft(icon = image))
        val file = folder.newFile(image.fileName)
        assertThat(open().state.value.icon).isEqualTo(image)

        file.delete()
        assertThat(open().state.value.icon).isEqualTo(WidgetIcon.AppIcon)
    }

    private companion object {
        const val WIDGET = 7
    }
}
