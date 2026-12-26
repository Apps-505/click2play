package com.leclaude.click2play.feature.library

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leclaude.click2play.R
import com.leclaude.click2play.core.emoji.Emojis
import com.leclaude.click2play.core.util.DurationFormat
import com.leclaude.click2play.domain.library.SortField
import com.leclaude.click2play.domain.model.AudioClip
import com.leclaude.click2play.ui.components.DestructiveTextButton
import com.leclaude.click2play.ui.components.DuplicatesDialog
import com.leclaude.click2play.ui.components.EmojiPickerDialog
import com.leclaude.click2play.ui.components.EmojiTile
import com.leclaude.click2play.ui.components.EmptyState
import com.leclaude.click2play.ui.components.NameDialog
import com.leclaude.click2play.ui.components.SearchField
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
        SearchField(
            value = state.query.search,
            onValueChange = onSearchChange,
            placeholder = stringResource(R.string.library_search_hint),
            modifier = Modifier.weight(1f),
        )
        Box {
            IconButton(onClick = { menuOpen = true }) {
                Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = stringResource(R.string.action_sort))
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
    onChangeEmoji: () -> Unit,
    onRename: () -> Unit,
    onTrim: () -> Unit,
    onDelete: () -> Unit,
) {
    val emojiName = Emojis.ofSound(clip.emoji).name(LocalConfiguration.current.locales[0])
    val date =
        remember(clip.importedAtEpochMs) {
            DateFormat.getDateInstance(DateFormat.SHORT).format(Date(clip.importedAtEpochMs))
        }
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = 1.dp,
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            EmojiTile(
                clip.emoji,
                Modifier.clickable(
                    onClickLabel = stringResource(R.string.action_change_emoji),
                    role = Role.Button,
                    onClick = onChangeEmoji,
                ).semantics { contentDescription = emojiName },
            )
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(
                    clip.displayName,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${DurationFormat.short(clip.durationMs)} · $date",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            PlayButton(isPlaying, onTogglePreview)
            ClipMenu(onChangeEmoji = onChangeEmoji, onRename = onRename, onTrim = onTrim, onDelete = onDelete)
        }
    }
}

@Composable
private fun PlayButton(isPlaying: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    FilledIconButton(
        onClick = onClick,
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = if (isPlaying) colors.tertiary else colors.primary,
            contentColor = if (isPlaying) colors.onTertiary else colors.onPrimary,
        ),
    ) {
        if (isPlaying) {
            Icon(Icons.Rounded.Stop, contentDescription = stringResource(R.string.action_stop))
        } else {
            Icon(painterResource(R.drawable.ic_play), contentDescription = stringResource(R.string.action_preview))
        }
    }
}

@Composable
private fun ClipMenu(onChangeEmoji: () -> Unit, onRename: () -> Unit, onTrim: () -> Unit, onDelete: () -> Unit) {
    var open by remember { mutableStateOf(false) }

    @Composable
    fun Item(label: Int, icon: ImageVector, action: () -> Unit) = DropdownMenuItem(
        text = { Text(stringResource(label)) },
        leadingIcon = { Icon(icon, contentDescription = null) },
        onClick = {
            open = false
            action()
        },
    )
    Box {
        IconButton(onClick = { open = true }) {
            Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.action_more))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            Item(R.string.action_rename, Icons.Rounded.Edit, onRename)
            Item(R.string.action_change_emoji, Icons.Rounded.EmojiEmotions, onChangeEmoji)
            Item(R.string.action_trim, Icons.Rounded.ContentCut, onTrim)
            Item(R.string.action_delete, Icons.Rounded.Delete, onDelete)
        }
    }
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

private fun sortArrow(ascending: Boolean) = if (ascending) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward
