package com.leclaude.click2play.feature.trim

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leclaude.click2play.core.util.tryAction
import com.leclaude.click2play.domain.audio.PreviewPlayer
import com.leclaude.click2play.domain.audio.WaveformExtractor
import com.leclaude.click2play.domain.model.AudioClip
import com.leclaude.click2play.domain.repository.AudioLibraryRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * État de l'écran de découpage.
 *
 * @property startMs début de la sélection.
 * @property endMs fin de la sélection.
 * @property playheadMs position de lecture affichée, ou `null` à l'arrêt.
 * @property suggestedName nom proposé pour l'extrait, quand il est demandé avant d'enregistrer ; sinon `null`.
 */
data class TrimUiState(
    val clip: AudioClip? = null,
    val peaks: FloatArray? = null,
    val waveformFailed: Boolean = false,
    val startMs: Long = 0,
    val endMs: Long = 0,
    val playheadMs: Long? = null,
    val suggestedName: String? = null,
    val isSaving: Boolean = false,
) {
    val selectionMs: Long get() = endMs - startMs

    /** Vrai si la sélection ne couvre plus tout le fichier : quitter la ferait perdre. */
    val hasChanges: Boolean get() = clip != null && (startMs != 0L || endMs != clip.durationMs)

    val canSave: Boolean get() = clip != null && !isSaving && selectionMs >= TrimSelection.MIN_SELECTION_MS

    // FloatArray n'implémente pas equals structurel : comparaison par référence suffisante ici.
    override fun equals(other: Any?): Boolean = other is TrimUiState &&
        clip == other.clip &&
        peaks === other.peaks &&
        waveformFailed == other.waveformFailed &&
        startMs == other.startMs &&
        endMs == other.endMs &&
        playheadMs == other.playheadMs &&
        suggestedName == other.suggestedName &&
        isSaving == other.isSaving

    override fun hashCode(): Int = listOf(
        clip,
        System.identityHashCode(peaks),
        waveformFailed,
        startMs,
        endMs,
        playheadMs,
        suggestedName,
        isSaving,
    ).hashCode()
}

/** Événements ponctuels. */
sealed interface TrimEvent {
    data class Saved(val newName: String) : TrimEvent

    data object SaveFailed : TrimEvent
}

class TrimViewModel
constructor(
    private val savedStateHandle: SavedStateHandle,
    private val repository: AudioLibraryRepository,
    private val waveformExtractor: WaveformExtractor,
    private val previewPlayer: PreviewPlayer,
) : ViewModel() {
    private val clipId: Long = checkNotNull(savedStateHandle[ARG_CLIP_ID])

    private val _state = MutableStateFlow(TrimUiState())
    val state: StateFlow<TrimUiState> = _state.asStateFlow()

    private val events = Channel<TrimEvent>(Channel.BUFFERED)
    val eventFlow: Flow<TrimEvent> = events.receiveAsFlow()

    private var playheadJob: Job? = null

    init {
        viewModelScope.launch {
            val clip = repository.getClip(clipId) ?: return@launch
            val (startMs, endMs) = savedSelection(clip) ?: (0L to clip.durationMs)
            _state.update { it.copy(clip = clip, startMs = startMs, endMs = endMs) }
            launch { saveSelection() }
            loadWaveform(clip)
        }
    }

    /** Sélection laissée à la fermeture de l'application par Android, si elle convient encore au fichier. */
    private fun savedSelection(clip: AudioClip): Pair<Long, Long>? {
        val startMs = savedStateHandle.get<Long>(KEY_START)
        val endMs = savedStateHandle.get<Long>(KEY_END)
        if (startMs == null || endMs == null) return null
        val isValid = startMs >= 0 && endMs <= clip.durationMs && endMs - startMs >= TrimSelection.MIN_SELECTION_MS
        return (startMs to endMs).takeIf { isValid }
    }

    private suspend fun saveSelection() = state.map { it.startMs to it.endMs }.distinctUntilChanged().collect {
        savedStateHandle[KEY_START] = it.first
        savedStateHandle[KEY_END] = it.second
    }

    @Suppress("TooGenericExceptionCaught") // Un fichier non décodable affiche un message.
    private suspend fun loadWaveform(clip: AudioClip) {
        try {
            val peaks = waveformExtractor.extract(repository.fileOf(clip), clip.durationMs)
            _state.update { it.copy(peaks = peaks) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Frontière : un fichier non décodable affiche un message au lieu de la forme d'onde.
            Log.w(TAG, "Waveform failed", e)
            _state.update { it.copy(waveformFailed = true) }
        }
    }

    /** Déplace le début de la sélection (bornée par la fin moins la durée minimale). */
    fun onStartChange(ms: Long) = _state.update { s ->
        s.copy(startMs = TrimSelection.clampStart(ms, s.endMs))
    }

    /** Déplace la fin de la sélection (bornée par le début plus la durée minimale). */
    fun onEndChange(ms: Long) = _state.update { s ->
        val duration = s.clip?.durationMs ?: return@update s
        s.copy(endMs = TrimSelection.clampEnd(ms, s.startMs, duration))
    }

    /** Déplace une poignée à la position [fraction] (0..1) de la durée. */
    fun onHandleMove(handle: TrimHandle, fraction: Float) {
        val duration = _state.value.clip?.durationMs ?: return
        val ms = TrimSelection.fractionToMs(fraction, duration)
        if (handle == TrimHandle.START) onStartChange(ms) else onEndChange(ms)
    }

    /** Décale une poignée de [deltaMs] (ajustement fin par les boutons ±0,1 s). */
    fun onNudge(handle: TrimHandle, deltaMs: Long) {
        val s = _state.value
        if (handle == TrimHandle.START) onStartChange(s.startMs + deltaMs) else onEndChange(s.endMs + deltaMs)
    }

    /** Lance ou arrête l'écoute de la sélection. */
    fun onTogglePlay() {
        val s = _state.value
        val clip = s.clip ?: return
        if (s.playheadMs != null) {
            stopPlayback()
            return
        }
        previewPlayer.play(PREVIEW_KEY, repository.fileOf(clip), s.startMs)
        playheadJob?.cancel()
        playheadJob =
            viewModelScope.launch {
                _state.update { it.copy(playheadMs = it.startMs) }
                while (isActive) {
                    delay(PLAYHEAD_TICK_MS)
                    val current = _state.value
                    val position = previewPlayer.positionMs
                    if (previewPlayer.playing.value == null || position >= current.endMs) break
                    _state.update { it.copy(playheadMs = position.coerceAtLeast(it.startMs)) }
                }
                stopPlayback()
            }
    }

    /** Demande le nom de l'extrait, en proposant « Nom (2) », « Nom (3) »… */
    fun onSaveClick() {
        if (!_state.value.canSave) return
        stopPlayback()
        viewModelScope.launch {
            val named = tryAction {
                val name = repository.suggestCopyName(clipId)
                _state.update { it.copy(suggestedName = name) }
            }
            if (!named) events.send(TrimEvent.SaveFailed)
        }
    }

    /** Ferme la demande de nom, sans rien enregistrer. */
    fun onSaveCancel() = _state.update { it.copy(suggestedName = null) }

    /** Enregistre l'extrait sous le nom [name]. */
    @Suppress("TooGenericExceptionCaught") // Toute erreur est signalée à l'utilisateur.
    fun onSave(name: String) {
        val s = _state.value
        if (!s.canSave) return
        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, suggestedName = null) }
            try {
                val created = repository.createTrimmedCopy(clipId, s.startMs, s.endMs, name)
                events.send(TrimEvent.Saved(created.displayName))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Frontière : toute erreur est journalisée et signalée à l'utilisateur.
                Log.w(TAG, "Trim failed", e)
                events.send(TrimEvent.SaveFailed)
            } finally {
                _state.update { it.copy(isSaving = false) }
            }
        }
    }

    fun stopPlayback() {
        playheadJob?.cancel()
        playheadJob = null
        previewPlayer.stop()
        _state.update { it.copy(playheadMs = null) }
    }

    override fun onCleared() {
        previewPlayer.release()
    }

    companion object {
        const val ARG_CLIP_ID = "clipId"

        /** Pas des boutons d'ajustement fin. */
        const val NUDGE_STEP_MS = 100L
        private const val TAG = "TrimViewModel"
        private const val KEY_START = "selectionStart"
        private const val KEY_END = "selectionEnd"
        private const val PREVIEW_KEY = "trim"
        private const val PLAYHEAD_TICK_MS = 40L
    }
}
