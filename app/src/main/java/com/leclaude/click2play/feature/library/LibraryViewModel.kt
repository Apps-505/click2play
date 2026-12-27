package com.leclaude.click2play.feature.library

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leclaude.click2play.domain.audio.PreviewPlayer
import com.leclaude.click2play.domain.library.LibraryQuery
import com.leclaude.click2play.domain.library.SortField
import com.leclaude.click2play.domain.model.AudioClip
import com.leclaude.click2play.domain.repository.AudioLibraryRepository
import com.leclaude.click2play.domain.repository.DeleteResult
import com.leclaude.click2play.domain.repository.DuplicateFile
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** État de l'écran Bibliothèque. */
data class LibraryUiState(
    val isLoading: Boolean = true,
    val clips: List<AudioClip> = emptyList(),
    val isLibraryEmpty: Boolean = true,
    val query: LibraryQuery = LibraryQuery(),
    val playingClipId: Long? = null,
    val isImporting: Boolean = false,
    val duplicates: List<DuplicateFile> = emptyList(),
)

/** Messages ponctuels affichés par l'écran. */
sealed interface LibraryMessage {
    data class Imported(val imported: Int, val failed: Int) : LibraryMessage

    data class DeleteBlocked(val clipName: String, val widgetNames: List<String>) : LibraryMessage
}

class LibraryViewModel
constructor(
    private val repository: AudioLibraryRepository,
    private val previewPlayer: PreviewPlayer,
) : ViewModel() {
    private val query = MutableStateFlow(LibraryQuery())
    private val isImporting = MutableStateFlow(false)
    private val duplicates = MutableStateFlow(emptyList<DuplicateFile>())
    private val messages = Channel<LibraryMessage>(Channel.BUFFERED)

    val messageFlow: Flow<LibraryMessage> = messages.receiveAsFlow()

    val uiState: StateFlow<LibraryUiState> =
        combine(
            repository.observeClips(),
            query,
            previewPlayer.playing,
            isImporting,
            duplicates,
        ) { clips, q, playing, importing, duplicateFiles ->
            LibraryUiState(
                isLoading = false,
                clips = q.apply(clips),
                isLibraryEmpty = clips.isEmpty(),
                query = q,
                playingClipId = playing as? Long,
                isImporting = importing,
                duplicates = duplicateFiles,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), LibraryUiState())

    fun onSearchChange(text: String) = query.update { it.copy(search = text) }

    /** Choisit le critère de tri ; un second appui sur le même critère inverse l'ordre. */
    fun onSortSelected(field: SortField) = query.update {
        if (it.sortField == field) {
            it.copy(ascending = !it.ascending)
        } else {
            it.copy(sortField = field, ascending = field == SortField.NAME)
        }
    }

    fun onImport(uris: List<Uri>) = import(uris.map(Uri::toString), allowDuplicates = false)

    /** Importe les doublons signalés après le dernier import. */
    fun onImportDuplicates() {
        val uris = duplicates.value.map { it.uri }
        onIgnoreDuplicates()
        import(uris, allowDuplicates = true)
    }

    fun onIgnoreDuplicates() {
        duplicates.value = emptyList()
    }

    private fun import(uris: List<String>, allowDuplicates: Boolean) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            isImporting.value = true
            try {
                val result = repository.import(uris, allowDuplicates)
                duplicates.value = result.duplicates
                if (result.imported + result.failed > 0) {
                    messages.send(LibraryMessage.Imported(result.imported, result.failed))
                }
            } finally {
                isImporting.value = false
            }
        }
    }

    fun onTogglePreview(clip: AudioClip) {
        if (previewPlayer.playing.value == clip.id) {
            previewPlayer.stop()
        } else {
            previewPlayer.play(clip.id, repository.fileOf(clip))
        }
    }

    fun onEmojiSelected(clip: AudioClip, emojiId: String) {
        viewModelScope.launch { repository.setEmoji(clip.id, emojiId) }
    }

    fun onRename(clip: AudioClip, newName: String) {
        if (newName.isBlank()) return
        viewModelScope.launch { repository.rename(clip.id, newName) }
    }

    fun onDelete(clip: AudioClip) {
        viewModelScope.launch {
            if (previewPlayer.playing.value == clip.id) previewPlayer.stop()
            when (val result = repository.delete(clip.id)) {
                DeleteResult.Deleted -> Unit

                is DeleteResult.InUse ->
                    messages.send(
                        LibraryMessage.DeleteBlocked(clip.displayName, result.widgetNames),
                    )
            }
        }
    }

    /** Arrête l'aperçu (ex. en quittant l'écran). */
    fun stopPreview() = previewPlayer.stop()

    override fun onCleared() {
        previewPlayer.release()
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
