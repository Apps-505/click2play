package com.leclaude.click2play.feature.library

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leclaude.click2play.R
import com.leclaude.click2play.core.util.DurationFormat
import com.leclaude.click2play.domain.library.SortField
import com.leclaude.click2play.domain.model.AudioClip
import com.leclaude.click2play.ui.components.DuplicatesDialog
import org.koin.compose.viewmodel.koinViewModel
import java.text.DateFormat
import java.util.Date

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
    onRename: (AudioClip, String) -> Unit,
    onTrim: (AudioClip) -> Unit,
    onDelete: (AudioClip) -> Unit,
) {
    var renaming by remember { mutableStateOf<AudioClip?>(null) }
    var deleting by remember { mutableStateOf<AudioClip?>(null) }

    Box(Modifier.fillMaxSize().padding(contentPadding)) {
        Column(Modifier.fillMaxSize()) {
            if (state.isImporting) LinearProgressIndicator(Modifier.fillMaxWidth())
            SearchAndSortBar(state, onSearchChange, onSortSelected)
            when {
                state.isLoading -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }

                state.isLibraryEmpty -> EmptyMessage(stringResource(R.string.library_empty))

                state.clips.isEmpty() -> EmptyMessage(stringResource(R.string.library_no_result))

                else ->
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 88.dp),
                    ) {
                        items(state.clips, key = { it.id }) { clip ->
                            ClipRow(
                                clip = clip,
                                isPlaying = state.playingClipId == clip.id,
                                onTogglePreview = { onTogglePreview(clip) },
                                onRename = { renaming = clip },
                                onTrim = { onTrim(clip) },
                                onDelete = { deleting = clip },
                            )
                            HorizontalDivider()
                        }
                    }
            }
        }
        ExtendedFloatingActionButton(
            onClick = onImportClick,
            icon = { Icon(Icons.Default.FileUpload, contentDescription = null) },
            text = { Text(stringResource(R.string.action_import)) },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
        )
    }

    renaming?.let { clip ->
        RenameDialog(
            initialName = clip.displayName,
            onDismiss = { renaming = null },
            onConfirm = {
                onRename(clip, it)
                renaming = null
            },
        )
    }
    deleting?.let { clip ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(R.string.delete_confirm_title)) },
            text = { Text(stringResource(R.string.delete_confirm_message, clip.displayName)) },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(clip)
                    deleting = null
                }) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}

@Composable
private fun SearchAndSortBar(
    state: LibraryUiState,
    onSearchChange: (String) -> Unit,
    onSortSelected: (SortField) -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            value = state.query.search,
            onValueChange = onSearchChange,
            modifier = Modifier.weight(1f),
            singleLine = true,
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            placeholder = { Text(stringResource(R.string.library_search_hint)) },
        )
        Box {
            IconButton(onClick = { menuOpen = true }) {
                Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = stringResource(R.string.action_sort))
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                SortField.entries.forEach { field ->
                    val selected = state.query.sortField == field
                    DropdownMenuItem(
                        text = {
                            Text(
                                stringResource(
                                    if (field == SortField.NAME) R.string.sort_by_name else R.string.sort_by_date,
                                ),
                            )
                        },
                        trailingIcon = if (selected) {
                            {
                                Icon(sortArrow(state.query.ascending), contentDescription = null)
                            }
                        } else {
                            null
                        },
                        onClick = {
                            onSortSelected(field)
                            menuOpen = false
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ClipRow(
    clip: AudioClip,
    isPlaying: Boolean,
    onTogglePreview: () -> Unit,
    onRename: () -> Unit,
    onTrim: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val date =
        remember(clip.importedAtEpochMs) {
            DateFormat.getDateInstance(DateFormat.SHORT).format(Date(clip.importedAtEpochMs))
        }
    ListItem(
        supportingContent = { Text("${DurationFormat.short(clip.durationMs)} · $date") },
        leadingContent = {
            IconButton(onClick = onTogglePreview) {
                Icon(
                    if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                    contentDescription = stringResource(
                        if (isPlaying) R.string.action_stop else R.string.action_preview,
                    ),
                )
            }
        },
        trailingContent = {
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.action_more))
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_rename)) },
                        leadingIcon = { Icon(Icons.Default.Edit, null) },
                        onClick = {
                            menuOpen = false
                            onRename()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_trim)) },
                        leadingIcon = { Icon(Icons.Default.ContentCut, null) },
                        onClick = {
                            menuOpen = false
                            onTrim()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_delete)) },
                        leadingIcon = { Icon(Icons.Default.Delete, null) },
                        onClick = {
                            menuOpen = false
                            onDelete()
                        },
                    )
                }
            }
        },
    ) {
        Text(clip.displayName, maxLines = 2)
    }
}

@Composable
private fun EmptyMessage(text: String) {
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Text(
            text,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Boîte de dialogue de saisie d'un nom (renommage). */
@Composable
fun RenameDialog(initialName: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.action_rename)) },
        text = {
            OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true)
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name.trim()) }, enabled = name.isNotBlank()) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

private fun sortArrow(ascending: Boolean) = if (ascending) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward
