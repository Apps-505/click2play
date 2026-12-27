package com.leclaude.click2play.feature.trim

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.leclaude.click2play.testing.FakeAudioLibraryRepository
import com.leclaude.click2play.testing.FakePreviewPlayer
import com.leclaude.click2play.testing.FakeWaveformExtractor
import com.leclaude.click2play.testing.MainDispatcherRule
import com.leclaude.click2play.testing.clip
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class TrimViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeAudioLibraryRepository(listOf(clip(CLIP_ID, "Buzzer", durationMs = 1_000)))
    private val player = FakePreviewPlayer()

    private fun viewModel(waveform: FakeWaveformExtractor = FakeWaveformExtractor(), clipId: Long = CLIP_ID) =
        TrimViewModel(handle(clipId), repository, waveform, player)

    private fun handle(clipId: Long = CLIP_ID) = SavedStateHandle(mapOf(TrimViewModel.ARG_CLIP_ID to clipId))

    @Test
    fun `selects the whole clip and shows its waveform`() = runTest {
        val waveform = FakeWaveformExtractor()
        val state = viewModel(waveform).state.value
        assertThat(state.startMs).isEqualTo(0)
        assertThat(state.endMs).isEqualTo(1_000)
        assertThat(state.peaks).isSameInstanceAs(waveform.peaks)
        assertThat(state.waveformFailed).isFalse()
        assertThat(state.canSave).isTrue()
    }

    @Test
    fun `an unreadable file still allows trimming, without waveform`() = runTest {
        val state = viewModel(FakeWaveformExtractor(IOException("unreadable"))).state.value
        assertThat(state.waveformFailed).isTrue()
        assertThat(state.peaks).isNull()
        assertThat(state.canSave).isTrue()
    }

    @Test
    fun `an unknown clip cannot be saved`() = runTest {
        val viewModel = viewModel(clipId = 99)
        viewModel.onSaveClick()
        viewModel.onSave("Buzzer (2)")
        assertThat(viewModel.state.value.suggestedName).isNull()
        assertThat(viewModel.state.value.canSave).isFalse()
        assertThat(repository.trims).isEmpty()
    }

    @Test
    fun `handles stay ordered and inside the clip`() = runTest {
        val viewModel = viewModel()
        viewModel.onHandleMove(TrimHandle.END, 0.5f)
        viewModel.onHandleMove(TrimHandle.START, 0.9f)
        assertThat(viewModel.state.value.startMs).isEqualTo(500 - TrimSelection.MIN_SELECTION_MS)
        viewModel.onNudge(TrimHandle.END, 10_000)
        assertThat(viewModel.state.value.endMs).isEqualTo(1_000)
        viewModel.onNudge(TrimHandle.START, -TrimViewModel.NUDGE_STEP_MS)
        assertThat(viewModel.state.value.startMs).isEqualTo(300)
    }

    @Test
    fun `only a modified selection is a change`() = runTest {
        val viewModel = viewModel()
        assertThat(viewModel.state.value.hasChanges).isFalse()
        viewModel.onStartChange(200)
        assertThat(viewModel.state.value.hasChanges).isTrue()
        viewModel.onStartChange(0)
        assertThat(viewModel.state.value.hasChanges).isFalse()
    }

    @Test
    fun `the selection comes back after Android closes the app`() = runTest {
        val handle = handle()
        TrimViewModel(handle, repository, FakeWaveformExtractor(), player).apply {
            onStartChange(200)
            onEndChange(600)
        }

        val state = TrimViewModel(handle, repository, FakeWaveformExtractor(), player).state.value

        assertThat(state.startMs).isEqualTo(200)
        assertThat(state.endMs).isEqualTo(600)
        assertThat(state.hasChanges).isTrue()
    }

    @Test
    fun `preview plays the selection and stops at its end`() = runTest {
        val viewModel = viewModel()
        viewModel.onStartChange(200)
        viewModel.onEndChange(600)

        viewModel.onTogglePlay()
        assertThat(player.lastStartMs).isEqualTo(200)
        assertThat(viewModel.state.value.playheadMs).isEqualTo(200)

        player.positionMs = 400
        advanceTimeBy(TICK_MS)
        assertThat(viewModel.state.value.playheadMs).isEqualTo(400)

        player.positionMs = 600
        advanceTimeBy(TICK_MS)
        assertThat(viewModel.state.value.playheadMs).isNull()
        assertThat(player.playing.value).isNull()
    }

    @Test
    fun `a second tap stops the preview`() = runTest {
        val viewModel = viewModel()
        viewModel.onTogglePlay()
        viewModel.onTogglePlay()
        assertThat(viewModel.state.value.playheadMs).isNull()
        assertThat(player.playing.value).isNull()
    }

    @Test
    fun `saving stops the preview and creates a copy of the selection`() = runTest {
        val viewModel = viewModel()
        viewModel.onStartChange(200)
        viewModel.onTogglePlay()
        viewModel.eventFlow.test {
            viewModel.onSaveClick()
            assertThat(viewModel.state.value.suggestedName).isEqualTo("Buzzer (2)")
            assertThat(repository.trims).isEmpty()
            viewModel.onSave("Short buzzer")
            assertThat(awaitItem()).isEqualTo(TrimEvent.Saved("Short buzzer"))
        }
        assertThat(repository.trims).containsExactly(Triple(CLIP_ID, 200L, 1_000L))
        assertThat(player.playing.value).isNull()
        assertThat(viewModel.state.value.isSaving).isFalse()
        assertThat(viewModel.state.value.suggestedName).isNull()
    }

    @Test
    fun `cancelling the name keeps the selection and saves nothing`() = runTest {
        val viewModel = viewModel()
        viewModel.onStartChange(200)
        viewModel.onSaveClick()
        viewModel.onSaveCancel()
        assertThat(viewModel.state.value.suggestedName).isNull()
        assertThat(viewModel.state.value.startMs).isEqualTo(200)
        assertThat(repository.trims).isEmpty()
    }

    @Test
    fun `a failed save is reported and can be retried`() = runTest {
        repository.trimError = IOException("disk full")
        val viewModel = viewModel()
        viewModel.eventFlow.test {
            viewModel.onSave("Buzzer (2)")
            assertThat(awaitItem()).isEqualTo(TrimEvent.SaveFailed)
        }
        assertThat(viewModel.state.value.canSave).isTrue()
    }

    @Test
    fun `a name that cannot be proposed is reported`() = runTest {
        val viewModel = viewModel()
        repository.failing = true
        viewModel.eventFlow.test {
            viewModel.onSaveClick()
            assertThat(awaitItem()).isEqualTo(TrimEvent.SaveFailed)
        }
        assertThat(viewModel.state.value.suggestedName).isNull()
    }

    @Test
    fun `leaving the screen releases the player`() = runTest {
        val store = ViewModelStore()
        store.put("trim", viewModel())
        store.clear()
        assertThat(player.released).isTrue()
    }

    private companion object {
        const val CLIP_ID = 1L

        /** Un peu plus que l'intervalle de rafraîchissement de la position. */
        const val TICK_MS = 50L
    }
}
