package com.leclaude.click2play.feature.library

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.leclaude.click2play.domain.library.SortField
import com.leclaude.click2play.media.preview.PreviewPlayer
import com.leclaude.click2play.testing.FakeAudioLibraryRepository
import com.leclaude.click2play.testing.MainDispatcherRule
import com.leclaude.click2play.testing.clip
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository =
        FakeAudioLibraryRepository(
            listOf(
                clip(1, "Buzzer", importedAt = 10),
                clip(2, "Applause", importedAt = 20),
            ),
        )

    // Créé à la demande, après l'installation de MainDispatcherRule.
    private val viewModel by lazy { LibraryViewModel(repository, PreviewPlayer()) }

    /** Garde `uiState` actif (partagé avec WhileSubscribed) pendant le test. */
    private fun TestScope.collectState() =
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

    @Test
    fun `lists clips newest first by default`() =
        runTest {
            collectState()
            val state = viewModel.uiState.first { !it.isLoading }
            assertThat(state.clips.map { it.displayName }).containsExactly("Applause", "Buzzer").inOrder()
            assertThat(state.isLibraryEmpty).isFalse()
        }

    @Test
    fun `selecting the same sort twice reverses the order`() =
        runTest {
            collectState()
            viewModel.onSortSelected(SortField.NAME)
            assertThat(
                viewModel.uiState.value.clips
                    .map { it.displayName },
            ).containsExactly("Applause", "Buzzer").inOrder()

            viewModel.onSortSelected(SortField.NAME)
            assertThat(
                viewModel.uiState.value.clips
                    .map { it.displayName },
            ).containsExactly("Buzzer", "Applause").inOrder()
        }

    @Test
    fun `search filters the list`() =
        runTest {
            collectState()
            viewModel.onSearchChange("buz")
            assertThat(
                viewModel.uiState.value.clips
                    .map { it.id },
            ).containsExactly(1L)
        }

    @Test
    fun `deleting a clip used by a widget is refused with the widget names`() =
        runTest {
            repository.usages = mapOf(1L to listOf("Jingles"))
            viewModel.messageFlow.test {
                viewModel.onDelete(repository.clips.value.first { it.id == 1L })
                assertThat(awaitItem()).isEqualTo(LibraryMessage.DeleteBlocked("Buzzer", listOf("Jingles")))
            }
            assertThat(repository.clips.value.map { it.id }).contains(1L)
        }

    @Test
    fun `deleting an unused clip removes it`() =
        runTest {
            collectState()
            viewModel.onDelete(repository.clips.value.first { it.id == 2L })
            assertThat(
                viewModel.uiState.value.clips
                    .map { it.id },
            ).containsExactly(1L)
        }
}
