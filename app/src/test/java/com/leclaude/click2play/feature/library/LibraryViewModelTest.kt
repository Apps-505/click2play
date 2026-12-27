package com.leclaude.click2play.feature.library

import android.app.Application
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.leclaude.click2play.domain.library.SortField
import com.leclaude.click2play.domain.repository.DuplicateFile
import com.leclaude.click2play.testing.FakeAudioLibraryRepository
import com.leclaude.click2play.testing.FakePreviewPlayer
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
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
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
    private val viewModel by lazy { LibraryViewModel(repository, FakePreviewPlayer()) }

    /** Garde `uiState` actif (partagé avec WhileSubscribed) pendant le test. */
    private fun TestScope.collectState() =
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

    @Test
    fun `duplicates are imported only if the user agrees`() = runTest {
        collectState()
        val duplicate = DuplicateFile(uri("a").toString(), "Buzz", "Buzzer")
        repository.duplicates = listOf(duplicate)

        viewModel.messageFlow.test {
            viewModel.onImport(listOf(uri("a"), uri("b")))
            assertThat(awaitItem()).isEqualTo(LibraryMessage.Imported(1, 0))
            assertThat(viewModel.uiState.value.duplicates).containsExactly(duplicate)

            viewModel.onImportDuplicates()
            assertThat(awaitItem()).isEqualTo(LibraryMessage.Imported(1, 0))
            assertThat(viewModel.uiState.value.duplicates).isEmpty()
        }
    }

    @Test
    fun `ignoring the duplicates imports nothing`() = runTest {
        collectState()
        val duplicate = DuplicateFile(uri("a").toString(), "Buzz", "Buzzer")
        repository.duplicates = listOf(duplicate)

        viewModel.messageFlow.test {
            viewModel.onImport(listOf(uri("a")))
            viewModel.onIgnoreDuplicates()
            assertThat(viewModel.uiState.value.duplicates).isEmpty()
            expectNoEvents()
        }
    }

    @Test
    fun `a failed action is reported and changes nothing`() = runTest {
        collectState()
        repository.failing = true
        val before = repository.clips.value
        viewModel.messageFlow.test {
            viewModel.onEmojiSelected(clip(1), "bell")
            assertThat(awaitItem()).isEqualTo(LibraryMessage.ActionFailed)
            viewModel.onRename(clip(1), "Gong")
            assertThat(awaitItem()).isEqualTo(LibraryMessage.ActionFailed)
            viewModel.onDelete(clip(1))
            assertThat(awaitItem()).isEqualTo(LibraryMessage.ActionFailed)
            viewModel.onImport(listOf(uri("a")))
            assertThat(awaitItem()).isEqualTo(LibraryMessage.ActionFailed)
        }
        assertThat(repository.clips.value).isEqualTo(before)
        assertThat(viewModel.uiState.value.isImporting).isFalse()
    }

    @Test
    fun `the chosen emoji is shown`() = runTest {
        collectState()
        viewModel.onEmojiSelected(clip(1), "bell")

        assertThat(viewModel.uiState.value.clips.single { it.id == 1L }.emoji).isEqualTo("bell")
    }

    private fun uri(name: String) = Uri.parse("content://test/$name")

    @Test
    fun `lists clips newest first by default`() = runTest {
        collectState()
        val state = viewModel.uiState.first { !it.isLoading }
        assertThat(state.clips.map { it.displayName }).containsExactly("Applause", "Buzzer").inOrder()
        assertThat(state.isLibraryEmpty).isFalse()
    }

    @Test
    fun `selecting the same sort twice reverses the order`() = runTest {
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
    fun `search filters the list`() = runTest {
        collectState()
        viewModel.onSearchChange("buz")
        assertThat(
            viewModel.uiState.value.clips
                .map { it.id },
        ).containsExactly(1L)
    }

    @Test
    fun `deleting a clip used by a widget is refused with the widget names`() = runTest {
        repository.usages = mapOf(1L to listOf("Jingles"))
        viewModel.messageFlow.test {
            viewModel.onDelete(repository.clips.value.first { it.id == 1L })
            assertThat(awaitItem()).isEqualTo(LibraryMessage.DeleteBlocked("Buzzer", listOf("Jingles")))
        }
        assertThat(repository.clips.value.map { it.id }).contains(1L)
    }

    @Test
    fun `deleting an unused clip removes it`() = runTest {
        collectState()
        viewModel.onDelete(repository.clips.value.first { it.id == 2L })
        assertThat(
            viewModel.uiState.value.clips
                .map { it.id },
        ).containsExactly(1L)
    }
}
