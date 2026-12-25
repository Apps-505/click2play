package com.leclaude.click2play.feature.widgetconfig

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leclaude.click2play.R
import com.leclaude.click2play.core.util.ColorUtils
import com.leclaude.click2play.core.util.DurationFormat
import com.leclaude.click2play.domain.model.AudioClip
import com.leclaude.click2play.domain.model.WidgetIcon
import com.leclaude.click2play.ui.components.DuplicatesDialog
import com.leclaude.click2play.ui.components.EmojiPickerDialog
import com.leclaude.click2play.ui.components.EmojiTile
import com.leclaude.click2play.ui.components.WidgetPreview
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

@OptIn(ExperimentalMaterial3Api::class)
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
            TopAppBar(
                title = {
                    Text(stringResource(if (state.isNew) R.string.config_title_new else R.string.config_title_edit))
                },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_cancel))
                    }
                },
                actions = {
                    TextButton(onClick = onSave, enabled = state.canSave) {
                        Icon(Icons.Rounded.Check, contentDescription = null)
                        Text(stringResource(R.string.action_save), Modifier.padding(start = 4.dp))
                    }
                },
            )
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
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(R.string.config_playlist_title),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedButton(onClick = { showAudioPicker = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Text(stringResource(R.string.config_add_files), Modifier.padding(start = 4.dp))
                    }
                }
                if (state.playlist.isEmpty()) {
                    Text(
                        stringResource(R.string.config_playlist_empty),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }
            itemsIndexed(state.playlist, key = { _, entry -> entry.key }) { index, entry ->
                ReorderableItem(reorderState, key = entry.key) { isDragging ->
                    Surface(tonalElevation = if (isDragging) 6.dp else 0.dp) {
                        ListItem(
                            leadingContent = {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("${index + 1}.", style = MaterialTheme.typography.labelLarge)
                                    EmojiTile(entry.clip.emoji, size = 40.dp)
                                }
                            },
                            supportingContent = { Text(DurationFormat.short(entry.clip.durationMs)) },
                            trailingContent = {
                                Row {
                                    IconButton(onClick = { onRemoveEntry(entry.key) }) {
                                        Icon(Icons.Rounded.Close, stringResource(R.string.action_remove))
                                    }
                                    IconButton(modifier = Modifier.draggableHandle(), onClick = {}) {
                                        Icon(Icons.Rounded.DragHandle, stringResource(R.string.action_reorder))
                                    }
                                }
                            },
                        ) {
                            Text(entry.clip.displayName, maxLines = 1)
                        }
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppearanceSection(
    state: WidgetConfigUiState,
    iconFile: File?,
    onNameChange: (String) -> Unit,
    onUseAppIcon: () -> Unit,
    onPickEmoji: () -> Unit,
    onPickIcon: () -> Unit,
    onColorChange: (Int) -> Unit,
    onCustomColor: () -> Unit,
) {
    Box(Modifier.padding(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                WidgetPreview(
                    name = state.name,
                    backgroundArgb = state.backgroundColorArgb,
                    iconFile = iconFile,
                    emojiId = (state.icon as? WidgetIcon.Emoji)?.id,
                    size = 88.dp,
                )
                OutlinedTextField(
                    value = state.name,
                    onValueChange = onNameChange,
                    label = { Text(stringResource(R.string.config_name_optional)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.weight(1f),
                )
            }

            Text(stringResource(R.string.config_icon), style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = state.icon is WidgetIcon.AppIcon,
                    onClick = onUseAppIcon,
                    label = { Text(stringResource(R.string.config_icon_app)) },
                )
                FilterChip(
                    selected = state.icon is WidgetIcon.Emoji,
                    onClick = onPickEmoji,
                    label = { Text(stringResource(R.string.config_icon_emoji)) },
                )
                FilterChip(
                    selected = state.icon is WidgetIcon.Custom,
                    onClick = onPickIcon,
                    label = {
                        val isCustom = state.icon is WidgetIcon.Custom
                        Text(stringResource(if (isCustom) R.string.config_icon_change else R.string.config_icon_custom))
                    },
                )
            }

            Text(stringResource(R.string.config_background), style = MaterialTheme.typography.titleMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ColorUtils.PALETTE.forEach { argb ->
                    ColorSwatch(argb, selected = argb == state.backgroundColorArgb) { onColorChange(argb) }
                }
                val isCustom = state.backgroundColorArgb !in ColorUtils.PALETTE
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            if (isCustom) {
                                Color(
                                    state.backgroundColorArgb,
                                )
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                        ).border(
                            width = if (isCustom) 3.dp else 1.dp,
                            color = MaterialTheme.colorScheme.outline,
                            shape = CircleShape,
                        ).clickable(onClick = onCustomColor),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.Palette,
                        contentDescription = stringResource(R.string.config_custom_color),
                        tint = if (isCustom) {
                            Color(
                                ColorUtils.contentColorFor(state.backgroundColorArgb),
                            )
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }
        }
    }
    HorizontalDivider()
}

@Composable
private fun ColorSwatch(argb: Int, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(Color(argb))
            .border(if (selected) 3.dp else 1.dp, MaterialTheme.colorScheme.outline, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = Color(ColorUtils.contentColorFor(argb)))
        }
    }
}
