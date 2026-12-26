package com.leclaude.click2play.feature.widgetconfig

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.leclaude.click2play.R
import com.leclaude.click2play.core.util.DurationFormat
import com.leclaude.click2play.domain.library.LibraryQuery
import com.leclaude.click2play.domain.library.SortField
import com.leclaude.click2play.domain.model.AudioClip
import com.leclaude.click2play.ui.components.EmojiTile
import com.leclaude.click2play.ui.components.SearchField

/**
 * Sélection de fichiers de la bibliothèque à ajouter à la playlist.
 *
 * Chaque appui sur un fichier l'ajoute à la sélection, dans l'ordre des appuis ;
 * appuyer deux fois l'ajoute deux fois (doublons permis).
 */
@Composable
fun AudioPickerDialog(
    library: List<AudioClip>,
    onDismiss: () -> Unit,
    onConfirm: (List<AudioClip>) -> Unit,
    onImport: () -> Unit,
) {
    val selection = remember { mutableStateListOf<AudioClip>() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.config_add_files)) },
        text = { AudioPickerContent(library, selection, onSelect = { selection += it }, onImport) },
        confirmButton = {
            TextButton(onClick = { onConfirm(selection.toList()) }, enabled = selection.isNotEmpty()) {
                Text(
                    if (selection.isEmpty()) {
                        stringResource(R.string.action_add)
                    } else {
                        pluralStringResource(R.plurals.config_add_n, selection.size, selection.size)
                    },
                )
            }
        },
        dismissButton = {
            Column {
                if (selection.isNotEmpty()) {
                    TextButton(onClick = { selection.clear() }) { Text(stringResource(R.string.action_clear)) }
                }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
            }
        },
    )
}

@Composable
internal fun AudioPickerContent(
    library: List<AudioClip>,
    selection: List<AudioClip>,
    onSelect: (AudioClip) -> Unit,
    onImport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var search by remember { mutableStateOf("") }
    val visible =
        remember(library, search) {
            LibraryQuery(search = search, sortField = SortField.NAME, ascending = true).apply(library)
        }
    Column(modifier) {
        SearchField(
            value = search,
            onValueChange = { search = it },
            placeholder = stringResource(R.string.library_search_hint),
            modifier = Modifier.fillMaxWidth(),
        )
        TextButton(onClick = onImport) {
            Icon(Icons.Rounded.Add, contentDescription = null)
            Text(stringResource(R.string.config_import_from_files))
        }
        if (library.isEmpty()) {
            Text(
                stringResource(R.string.library_empty_title),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        LazyColumn(Modifier.heightIn(max = 360.dp)) {
            items(visible, key = { it.id }) { clip ->
                val count = selection.count { it.id == clip.id }
                ListItem(
                    onClick = { onSelect(clip) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    leadingContent = { EmojiTile(clip.emoji, size = 40.dp) },
                    supportingContent = { Text(DurationFormat.short(clip.durationMs)) },
                    trailingContent = {
                        if (count > 0) Badge { Text("×$count") } else Icon(Icons.Rounded.Add, null)
                    },
                ) {
                    Text(clip.displayName)
                }
            }
        }
    }
}
