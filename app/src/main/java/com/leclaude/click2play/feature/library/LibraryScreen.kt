package com.leclaude.click2play.feature.library

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leclaude.click2play.R
import com.leclaude.click2play.domain.library.SortField
import com.leclaude.click2play.domain.model.AudioClip
import com.leclaude.click2play.ui.components.DestructiveTextButton
import com.leclaude.click2play.ui.components.DuplicatesDialog
import com.leclaude.click2play.ui.components.EmojiPickerDialog
import com.leclaude.click2play.ui.components.EmptyState
import com.leclaude.click2play.ui.components.NameDialog
import org.koin.compose.viewmodel.koinViewModel

/** Types MIME acceptés à l'import : tous les formats audio. */
private val AUDIO_MIME_TYPES = arrayOf("audio/*", "application/ogg")

/**
 * Écran Bibliothèque : import, recherche, tri, aperçu, renommage, découpage et suppression.
 *
 * @param onTrim ouvre l'écran de découpage du clip donné.
 */
@Composable
fun LibraryRoute(
    snackbarHostState: SnackbarHostState,
    onTrim: (Long) -> Unit,
    contentPadding: PaddingValues,
    viewModel: LibraryViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val resources = LocalResources.current
    var blocked by remember { mutableStateOf<LibraryMessage.DeleteBlocked?>(null) }

    val importLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.OpenMultipleDocuments(),
        ) { uris -> viewModel.onImport(uris) }

    LaunchedEffect(viewModel) {
        viewModel.messageFlow.collect { message ->
            when (message) {
                is LibraryMessage.Imported -> {
                    val res = resources
                    val text =
                        buildString {
                            append(res.getQuantityString(R.plurals.import_success, message.imported, message.imported))
                            if (message.failed > 0) {
                                append(" — ")
                                append(res.getQuantityString(R.plurals.import_failed, message.failed, message.failed))
                            }
                        }
                    snackbarHostState.showSnackbar(text)
                }

                is LibraryMessage.DeleteBlocked -> blocked = message

                LibraryMessage.ActionFailed ->
                    snackbarHostState.showSnackbar(resources.getString(R.string.action_failed))
            }
        }
    }
    DisposableEffect(Unit) { onDispose { viewModel.stopPreview() } }

    LibraryScreen(
        state = state,
        contentPadding = contentPadding,
        onImportClick = { importLauncher.launch(AUDIO_MIME_TYPES) },
        onSearchChange = viewModel::onSearchChange,
        onSortSelected = viewModel::onSortSelected,
        onTogglePreview = viewModel::onTogglePreview,
        onEmojiSelected = viewModel::onEmojiSelected,
        onRename = viewModel::onRename,
        onTrim = {
            viewModel.stopPreview()
            onTrim(it.id)
        },
        onDelete = viewModel::onDelete,
    )

    if (state.duplicates.isNotEmpty()) {
        DuplicatesDialog(state.duplicates, viewModel::onIgnoreDuplicates, viewModel::onImportDuplicates)
    }

    blocked?.let { message ->
        AlertDialog(
            onDismissRequest = { blocked = null },
            confirmButton = { TextButton(onClick = { blocked = null }) { Text(stringResource(R.string.action_ok)) } },
            title = { Text(stringResource(R.string.delete_blocked_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.delete_blocked_message,
                        message.clipName,
                        message.widgetNames.joinToString(", "),
                    ),
                )
            },
        )
    }
}

@Composable
fun LibraryScreen(
    state: LibraryUiState,
    contentPadding: PaddingValues,
    onImportClick: () -> Unit,
    onSearchChange: (String) -> Unit,
    onSortSelected: (SortField) -> Unit,
    onTogglePreview: (AudioClip) -> Unit,
    onEmojiSelected: (AudioClip, String) -> Unit,
    onRename: (AudioClip, String) -> Unit,
    onTrim: (AudioClip) -> Unit,
    onDelete: (AudioClip) -> Unit,
) {
    var renaming by remember { mutableStateOf<AudioClip?>(null) }
    var deleting by remember { mutableStateOf<AudioClip?>(null) }
    var changingEmoji by remember { mutableStateOf<AudioClip?>(null) }

    Box(Modifier.fillMaxSize().padding(contentPadding)) {
        Column(Modifier.fillMaxSize()) {
            if (state.isImporting) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (!state.isLibraryEmpty) SearchAndSortBar(state, onSearchChange, onSortSelected)
            when {
                state.isLoading -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }

                state.isLibraryEmpty ->
                    EmptyState(stringResource(R.string.library_empty_title), stringResource(R.string.library_empty)) {
                        AddSoundButton(onImportClick)
                    }

                state.clips.isEmpty() ->
                    Text(
                        stringResource(R.string.library_no_result),
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth().padding(32.dp),
                    )

                else ->
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(state.clips, key = { it.id }) { clip ->
                            ClipRow(
                                clip = clip,
                                isPlaying = state.playingClipId == clip.id,
                                onTogglePreview = { onTogglePreview(clip) },
                                onChangeEmoji = { changingEmoji = clip },
                                onRename = { renaming = clip },
                                onTrim = { onTrim(clip) },
                                onDelete = { deleting = clip },
                            )
                        }
                    }
            }
        }
        if (!state.isLoading && !state.isLibraryEmpty) {
            AddSoundButton(onImportClick, Modifier.align(Alignment.BottomEnd).padding(16.dp))
        }
    }

    changingEmoji?.let { clip ->
        EmojiPickerDialog(
            selectedId = clip.emoji,
            onDismiss = { changingEmoji = null },
            onSelect = {
                onEmojiSelected(clip, it)
                changingEmoji = null
            },
        )
    }
    renaming?.let { clip ->
        NameDialog(
            title = stringResource(R.string.action_rename),
            initialName = clip.displayName,
            onDismiss = { renaming = null },
            onConfirm = {
                onRename(clip, it)
                renaming = null
            },
        )
    }
    deleting?.let { clip ->
        DeleteClipDialog(
            name = clip.displayName,
            onDismiss = { deleting = null },
            onDelete = {
                onDelete(clip)
                deleting = null
            },
        )
    }
}

@Composable
internal fun DeleteClipDialog(name: String, onDismiss: () -> Unit, onDelete: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.delete_confirm_title)) },
        text = { Text(stringResource(R.string.delete_confirm_message, name)) },
        confirmButton = { DestructiveTextButton(stringResource(R.string.action_delete), onDelete) },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

/** Action principale de l'écran, en orange. */
@Composable
private fun AddSoundButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    ExtendedFloatingActionButton(
        onClick = onClick,
        icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
        text = { Text(stringResource(R.string.action_import)) },
        shape = CircleShape,
        containerColor = MaterialTheme.colorScheme.tertiary,
        contentColor = MaterialTheme.colorScheme.onTertiary,
        modifier = modifier,
    )
}
