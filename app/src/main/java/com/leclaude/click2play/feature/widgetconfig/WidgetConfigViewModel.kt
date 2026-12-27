package com.leclaude.click2play.feature.widgetconfig

import android.appwidget.AppWidgetManager
import android.net.Uri
import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leclaude.click2play.core.di.ApplicationScope
import com.leclaude.click2play.core.util.ColorUtils
import com.leclaude.click2play.core.util.tryAction
import com.leclaude.click2play.domain.model.AudioClip
import com.leclaude.click2play.domain.model.WidgetIcon
import com.leclaude.click2play.domain.model.WidgetSettings
import com.leclaude.click2play.domain.repository.AudioLibraryRepository
import com.leclaude.click2play.domain.repository.DuplicateFile
import com.leclaude.click2play.domain.repository.WidgetRefresher
import com.leclaude.click2play.domain.repository.WidgetRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

/**
 * Élément de la playlist en cours d'édition.
 *
 * @property key clé unique dans la liste (un même clip peut apparaître plusieurs fois).
 */
data class PlaylistEntry(val key: Long, val clip: AudioClip)

/** Réglages d'un widget : à l'ouverture de l'écran, pour savoir s'ils ont changé, ou en cours de saisie. */
data class WidgetConfigDraft(
    val name: String = "",
    val icon: WidgetIcon = WidgetIcon.AppIcon,
    val backgroundColorArgb: Int = ColorUtils.DEFAULT_BACKGROUND,
    val clipIds: List<Long> = emptyList(),
)

/** État de l'écran de configuration d'un widget. */
data class WidgetConfigUiState(
    val isLoading: Boolean = true,
    val isNew: Boolean = true,
    val name: String = "",
    val icon: WidgetIcon = WidgetIcon.AppIcon,
    val backgroundColorArgb: Int = ColorUtils.DEFAULT_BACKGROUND,
    val playlist: List<PlaylistEntry> = emptyList(),
    val isBusy: Boolean = false,
    val duplicates: List<DuplicateFile> = emptyList(),
    val initial: WidgetConfigDraft = WidgetConfigDraft(),
) {
    val draft: WidgetConfigDraft
        get() = WidgetConfigDraft(name, icon, backgroundColorArgb, playlist.map { it.clip.id })

    /** Vrai si quitter ferait perdre un réglage ; un changement annulé à la main n'en est pas un. */
    val hasChanges: Boolean
        get() = !isLoading && draft.copy(name = name.trim()) != initial

    /** Le nom est facultatif : seule une playlist non vide est exigée. */
    val canSave: Boolean get() = !isLoading && !isBusy && playlist.isNotEmpty()
}

sealed interface WidgetConfigEvent {
    data object Saved : WidgetConfigEvent

    data object SaveFailed : WidgetConfigEvent

    data object IconImportFailed : WidgetConfigEvent

    /** L'action demandée a échoué : rien n'a changé. */
    data object ActionFailed : WidgetConfigEvent

    data class AudioImported(val imported: Int, val failed: Int) : WidgetConfigEvent
}

/**
 * Création et modification d'un widget : nom, icône, couleur et playlist.
 *
 * L'identifiant du widget est lu dans les extras de l'activité
 * ([AppWidgetManager.EXTRA_APPWIDGET_ID]), transmis par Koin via [SavedStateHandle].
 */
class WidgetConfigViewModel
constructor(
    savedStateHandle: SavedStateHandle,
    private val widgetRepository: WidgetRepository,
    private val libraryRepository: AudioLibraryRepository,
    private val refresher: WidgetRefresher,
    @ApplicationScope private val applicationScope: CoroutineScope,
) : ViewModel() {
    val appWidgetId: Int =
        savedStateHandle[AppWidgetManager.EXTRA_APPWIDGET_ID] ?: AppWidgetManager.INVALID_APPWIDGET_ID

    private val _state = MutableStateFlow(WidgetConfigUiState())
    val state: StateFlow<WidgetConfigUiState> = _state.asStateFlow()

    /** Bibliothèque complète, pour la boîte de sélection de fichiers. */
    val library: StateFlow<List<AudioClip>> =
        libraryRepository
            .observeClips()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val events = Channel<WidgetConfigEvent>(Channel.BUFFERED)
    val eventFlow: Flow<WidgetConfigEvent> = events.receiveAsFlow()

    private var nextKey = 0L

    /** Icônes importées pendant cette édition et pas (encore) enregistrées. */
    private val pendingIcons = mutableSetOf<WidgetIcon.Custom>()
    private var savedIcon: WidgetIcon? = null

    private val savedDraft = SavedWidgetDraft(savedStateHandle)

    /** Une image ou des sons choisis hors de l'application peuvent arriver avant la fin de ce chargement. */
    private val loading: Job = viewModelScope.launch {
        val existing = widgetRepository.getSettings(appWidgetId)
        savedIcon = existing?.icon
        val initial = existing?.toDraft() ?: WidgetConfigDraft()
        // Si Android n'a fermé que l'écran, onCleared a effacé l'image importée.
        val draft = savedDraft.read()?.let {
            if (iconFile(it.icon)?.exists() == false) it.copy(icon = initial.icon) else it
        }
        // Image importée avant la fermeture de l'application, pas encore enregistrée.
        (draft?.icon as? WidgetIcon.Custom)?.takeIf { it != savedIcon }?.let { pendingIcons += it }
        // Un son supprimé entre-temps n'est pas repris.
        val playlist = draft?.clipIds?.mapNotNull { libraryRepository.getClip(it) } ?: existing?.playlist.orEmpty()
        val shown = draft ?: initial
        _state.value = WidgetConfigUiState(
            isLoading = false,
            isNew = existing == null,
            name = shown.name,
            icon = shown.icon,
            backgroundColorArgb = shown.backgroundColorArgb,
            playlist = playlist.map { PlaylistEntry(nextKey++, it) },
            initial = initial,
        )
    }

    init {
        viewModelScope.launch {
            loading.join()
            _state.map { it.draft }.distinctUntilChanged().collect(savedDraft::write)
        }
    }

    fun onNameChange(name: String) = _state.update { it.copy(name = name) }

    fun onColorChange(argb: Int) = _state.update { it.copy(backgroundColorArgb = argb) }

    fun onUseAppIcon() = _state.update { it.copy(icon = WidgetIcon.AppIcon) }

    fun onEmojiSelected(emojiId: String) = _state.update { it.copy(icon = WidgetIcon.Emoji(emojiId)) }

    @Suppress("TooGenericExceptionCaught") // Toute erreur est signalée à l'utilisateur.
    fun onIconPicked(uri: Uri?) {
        uri ?: return
        viewModelScope.launch {
            loading.join()
            _state.update { it.copy(isBusy = true) }
            try {
                val icon = widgetRepository.importIcon(uri.toString())
                pendingIcons += icon
                _state.update { it.copy(icon = icon) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Frontière : toute erreur est journalisée et signalée à l'utilisateur.
                Log.w(TAG, "Icon import failed", e)
                events.send(WidgetConfigEvent.IconImportFailed)
            } finally {
                _state.update { it.copy(isBusy = false) }
            }
        }
    }

    /** Ajoute des clips à la fin de la playlist, dans l'ordre donné (doublons permis). */
    fun onAddClips(clips: List<AudioClip>) = _state.update { s ->
        s.copy(playlist = s.playlist + clips.map { PlaylistEntry(nextKey++, it) })
    }

    fun onRemoveEntry(key: Long) = _state.update { s ->
        s.copy(playlist = s.playlist.filterNot { it.key == key })
    }

    /** Déplace l'élément [fromKey] à la place de [toKey] (glisser-déposer). */
    fun onMoveEntry(fromKey: Long, toKey: Long) = _state.update { s ->
        val from = s.playlist.indexOfFirst { it.key == fromKey }
        val to = s.playlist.indexOfFirst { it.key == toKey }
        if (from < 0 || to < 0) return@update s
        s.copy(playlist = s.playlist.toMutableList().apply { add(to, removeAt(from)) })
    }

    /** Importe des fichiers audio dans la bibliothèque depuis l'écran de configuration. */
    fun onImportAudio(uris: List<Uri>) = importAudio(uris.map(Uri::toString), allowDuplicates = false)

    /** Importe les doublons signalés après le dernier import. */
    fun onImportDuplicates() {
        val uris = _state.value.duplicates.map { it.uri }
        onIgnoreDuplicates()
        importAudio(uris, allowDuplicates = true)
    }

    fun onIgnoreDuplicates() = _state.update { it.copy(duplicates = emptyList()) }

    private fun importAudio(uris: List<String>, allowDuplicates: Boolean) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            loading.join()
            _state.update { it.copy(isBusy = true) }
            val done = tryAction {
                val result = libraryRepository.import(uris, allowDuplicates)
                _state.update { it.copy(duplicates = result.duplicates) }
                if (result.imported + result.failed > 0) {
                    events.send(WidgetConfigEvent.AudioImported(result.imported, result.failed))
                }
            }
            _state.update { it.copy(isBusy = false) }
            if (!done) events.send(WidgetConfigEvent.ActionFailed)
        }
    }

    @Suppress("TooGenericExceptionCaught") // Toute erreur est signalée à l'utilisateur.
    fun onSave() {
        val s = _state.value
        if (!s.canSave || appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true) }
            try {
                widgetRepository.save(
                    WidgetSettings(
                        appWidgetId = appWidgetId,
                        name = s.name.trim(),
                        icon = s.icon,
                        backgroundColorArgb = s.backgroundColorArgb,
                        playlist = s.playlist.map { it.clip },
                    ),
                )
                savedIcon = s.icon
                (s.icon as? WidgetIcon.Custom)?.let { pendingIcons -= it }
                refresher.refresh(appWidgetId)
                events.send(WidgetConfigEvent.Saved)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Frontière : toute erreur est journalisée et signalée à l'utilisateur.
                Log.w(TAG, "Save failed", e)
                events.send(WidgetConfigEvent.SaveFailed)
            } finally {
                _state.update { it.copy(isBusy = false) }
            }
        }
    }

    fun iconFile(icon: WidgetIcon): File? = (icon as? WidgetIcon.Custom)?.let(widgetRepository::fileOf)

    override fun onCleared() {
        // Les images importées mais non retenues sont supprimées.
        val orphans = pendingIcons.filter { it != savedIcon }
        if (orphans.isNotEmpty()) {
            applicationScope.launch { orphans.forEach { widgetRepository.deleteIconFile(it) } }
        }
    }

    private companion object {
        const val TAG = "WidgetConfigVM"
    }
}

private fun WidgetSettings.toDraft() = WidgetConfigDraft(name.trim(), icon, backgroundColorArgb, playlist.map { it.id })
