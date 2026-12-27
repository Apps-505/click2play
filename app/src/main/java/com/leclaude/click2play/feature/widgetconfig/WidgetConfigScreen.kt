package com.leclaude.click2play.feature.widgetconfig

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leclaude.click2play.R
import com.leclaude.click2play.domain.model.AudioClip
import com.leclaude.click2play.domain.model.WidgetIcon
import com.leclaude.click2play.ui.components.DuplicatesDialog
import com.leclaude.click2play.ui.components.EmojiPickerDialog
import com.leclaude.click2play.ui.components.leaveGuard
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import java.io.File

private const val KEY_HEADER = "header"
private const val KEY_PLAYLIST_TITLE = "playlist_title"

@Composable
fun WidgetConfigRoute(viewModel: WidgetConfigViewModel, onClose: () -> Unit, onSaved: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val library by viewModel.library.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val resources = LocalResources.current

    val iconPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
            viewModel.onIconPicked(it)
        }
    val audioPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) {
            viewModel.onImportAudio(it)
        }

    LaunchedEffect(viewModel) {
        viewModel.eventFlow.collect { event ->
            val res = resources
            when (event) {
                WidgetConfigEvent.Saved -> onSaved()

                WidgetConfigEvent.SaveFailed ->
                    snackbarHostState.showSnackbar(
                        res.getString(R.string.config_save_failed),
                    )

                WidgetConfigEvent.IconImportFailed ->
                    snackbarHostState.showSnackbar(
                        res.getString(R.string.config_icon_failed),
                    )

                WidgetConfigEvent.ActionFailed ->
                    snackbarHostState.showSnackbar(
                        res.getString(R.string.action_failed),
                    )

                is WidgetConfigEvent.AudioImported -> {
                    val text =
                        buildString {
                            append(res.getQuantityString(R.plurals.import_success, event.imported, event.imported))
                            if (event.failed > 0) {
                                append(" — ")
                                append(res.getQuantityString(R.plurals.import_failed, event.failed, event.failed))
                            }
                        }
                    snackbarHostState.showSnackbar(text)
                }
            }
        }
    }

    WidgetConfigScreen(
        state = state,
        library = library,
        snackbarHostState = snackbarHostState,
        iconFile = viewModel::iconFile,
        onClose = leaveGuard(state.hasChanges, onClose),
        onSave = viewModel::onSave,
        onNameChange = viewModel::onNameChange,
        onUseAppIcon = viewModel::onUseAppIcon,
        onEmojiSelected = viewModel::onEmojiSelected,
        onPickIcon = { iconPicker.launch(arrayOf("image/*")) },
        onColorChange = viewModel::onColorChange,
        onAddClips = viewModel::onAddClips,
        onImportAudio = { audioPicker.launch(arrayOf("audio/*", "application/ogg")) },
        onRemoveEntry = viewModel::onRemoveEntry,
        onMoveEntry = viewModel::onMoveEntry,
    )

    if (state.duplicates.isNotEmpty()) {
        DuplicatesDialog(state.duplicates, viewModel::onIgnoreDuplicates, viewModel::onImportDuplicates)
    }
}

@Composable
fun WidgetConfigScreen(
    state: WidgetConfigUiState,
    library: List<AudioClip>,
    snackbarHostState: SnackbarHostState,
    iconFile: (WidgetIcon) -> File?,
    onClose: () -> Unit,
    onSave: () -> Unit,
    onNameChange: (String) -> Unit,
    onUseAppIcon: () -> Unit,
    onEmojiSelected: (String) -> Unit,
    onPickIcon: () -> Unit,
    onColorChange: (Int) -> Unit,
    onAddClips: (List<AudioClip>) -> Unit,
    onImportAudio: () -> Unit,
    onRemoveEntry: (Long) -> Unit,
    onMoveEntry: (Long, Long) -> Unit,
) {
    var showAudioPicker by remember { mutableStateOf(false) }
    var showColorPicker by remember { mutableStateOf(false) }
    var showEmojiPicker by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val reorderState =
        rememberReorderableLazyListState(listState) { from, to ->
            val fromKey = from.key as? Long
            val toKey = to.key as? Long
            if (fromKey != null && toKey != null) onMoveEntry(fromKey, toKey)
        }

    Scaffold(
        topBar = {
            WidgetConfigTopBar(isNew = state.isNew, canSave = state.canSave, onClose = onClose, onSave = onSave)
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().padding(padding),
        ) {
            if (state.isBusy || state.isLoading) {
                item(key = "progress") { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            }
            item(key = KEY_HEADER) {
                AppearanceSection(
                    state = state,
                    iconFile = iconFile(state.icon),
                    onNameChange = onNameChange,
                    onUseAppIcon = onUseAppIcon,
                    onPickEmoji = { showEmojiPicker = true },
                    onPickIcon = onPickIcon,
                    onColorChange = onColorChange,
                    onCustomColor = { showColorPicker = true },
                )
            }
            item(key = KEY_PLAYLIST_TITLE) {
                PlaylistHeader(isEmpty = state.playlist.isEmpty(), onAddFiles = { showAudioPicker = true })
            }
            itemsIndexed(state.playlist, key = { _, entry -> entry.key }) { index, entry ->
                ReorderableItem(reorderState, key = entry.key) { isDragging ->
                    Surface(tonalElevation = if (isDragging) 6.dp else 0.dp) {
                        PlaylistItem(
                            position = index + 1,
                            clip = entry.clip,
                            onRemove = { onRemoveEntry(entry.key) },
                            dragHandle = {
                                IconButton(modifier = Modifier.draggableHandle(), onClick = {}) {
                                    Icon(Icons.Rounded.DragHandle, stringResource(R.string.action_reorder))
                                }
                            },
                        )
                    }
                }
            }
        }
    }

    if (showAudioPicker) {
        AudioPickerDialog(
            library = library,
            onDismiss = { showAudioPicker = false },
            onConfirm = {
                onAddClips(it)
                showAudioPicker = false
            },
            onImport = onImportAudio,
        )
    }
    if (showEmojiPicker) {
        EmojiPickerDialog(
            selectedId = (state.icon as? WidgetIcon.Emoji)?.id,
            onDismiss = { showEmojiPicker = false },
            onSelect = {
                onEmojiSelected(it)
                showEmojiPicker = false
            },
        )
    }
    if (showColorPicker) {
        ColorPickerDialog(
            initialArgb = state.backgroundColorArgb,
            onDismiss = { showColorPicker = false },
            onConfirm = {
                onColorChange(it)
                showColorPicker = false
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WidgetConfigTopBar(isNew: Boolean, canSave: Boolean, onClose: () -> Unit, onSave: () -> Unit) {
    TopAppBar(
        title = {
            Text(stringResource(if (isNew) R.string.config_title_new else R.string.config_title_edit))
        },
        navigationIcon = {
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_cancel))
            }
        },
        actions = {
            TextButton(onClick = onSave, enabled = canSave) {
                Icon(Icons.Rounded.Check, contentDescription = null)
                Text(stringResource(R.string.action_save), Modifier.padding(start = 4.dp))
            }
        },
    )
}
