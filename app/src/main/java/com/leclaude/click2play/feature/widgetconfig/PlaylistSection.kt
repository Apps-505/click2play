package com.leclaude.click2play.feature.widgetconfig

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.leclaude.click2play.R
import com.leclaude.click2play.core.util.DurationFormat
import com.leclaude.click2play.domain.model.AudioClip
import com.leclaude.click2play.ui.components.EmojiTile

/** Titre de la liste de lecture, bouton d'ajout, et message quand elle est vide. */
@Composable
internal fun PlaylistHeader(isEmpty: Boolean, onAddFiles: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.config_playlist_title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f),
        )
        OutlinedButton(onClick = onAddFiles) {
            Icon(Icons.Rounded.Add, contentDescription = null)
            Text(stringResource(R.string.config_add_files), Modifier.padding(start = 4.dp))
        }
    }
    if (isEmpty) {
        Text(
            stringResource(R.string.config_playlist_empty),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}

/** Un son de la liste. [handleModifier] rend la poignée déplaçable. */
@Composable
internal fun PlaylistItem(position: Int, clip: AudioClip, handleModifier: Modifier, onRemove: () -> Unit) {
    ListItem(
        leadingContent = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("$position.", style = MaterialTheme.typography.labelLarge)
                EmojiTile(clip.emoji, size = 40.dp)
            }
        },
        supportingContent = { Text(DurationFormat.short(clip.durationMs)) },
        trailingContent = {
            Row {
                IconButton(onClick = onRemove) {
                    Icon(Icons.Rounded.Close, stringResource(R.string.action_remove))
                }
                IconButton(modifier = handleModifier, onClick = {}) {
                    Icon(Icons.Rounded.DragHandle, stringResource(R.string.action_reorder))
                }
            }
        },
    ) {
        Text(clip.displayName)
    }
}
