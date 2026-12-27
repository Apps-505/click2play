package com.leclaude.click2play.feature.widgets

import com.google.common.truth.Truth.assertThat
import com.leclaude.click2play.domain.model.WidgetIcon
import com.leclaude.click2play.domain.model.WidgetSettings
import com.leclaude.click2play.domain.repository.WidgetRefresher
import com.leclaude.click2play.testing.FakeWidgetRepository
import com.leclaude.click2play.testing.MainDispatcherRule
import com.leclaude.click2play.testing.clip
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import java.io.File

class WidgetsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeWidgetRepository(widget(1), widget(2), widget(3))

    private val refresher = object : WidgetRefresher {
        var active = listOf(1, 3)

        override suspend fun refresh(appWidgetId: Int) = Unit

        override fun activeWidgetIds() = active
    }

    // Créé à la demande, après l'installation de MainDispatcherRule.
    private val viewModel by lazy { WidgetsViewModel(repository, refresher) }

    private suspend fun shownIds() = viewModel.uiState.map { it.widgets }.filterNotNull().first().map { it.appWidgetId }

    @Test
    fun `the settings of widgets removed from the home screen are cleaned up`() = runTest {
        assertThat(shownIds()).containsExactly(1, 3)
        assertThat(repository.settings.value.keys).containsExactly(1, 3)
    }

    @Test
    fun `a widget configured but not placed is not listed`() = runTest {
        viewModel
        repository.save(widget(4))
        assertThat(shownIds()).containsExactly(1, 3)
    }

    @Test
    fun `only a custom icon has a file`() {
        repository.iconsDir = File("icons")
        assertThat(viewModel.iconFile(WidgetIcon.Custom("a.png"))).isEqualTo(File("icons", "a.png"))
        assertThat(viewModel.iconFile(WidgetIcon.Emoji("party"))).isNull()
    }

    private fun widget(id: Int) = WidgetSettings(
        appWidgetId = id,
        name = "Widget $id",
        icon = WidgetIcon.Emoji("party"),
        backgroundColorArgb = 0,
        playlist = listOf(clip(id.toLong())),
    )
}
