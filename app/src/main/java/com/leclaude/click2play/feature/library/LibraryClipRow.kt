package com.leclaude.click2play.feature.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.leclaude.click2play.R
import com.leclaude.click2play.core.emoji.Emojis
import com.leclaude.click2play.core.util.DurationFormat
import com.leclaude.click2play.domain.model.AudioClip
import com.leclaude.click2play.ui.components.EmojiTile
import java.text.DateFormat
import java.util.Date

/** Un son de la bibliothèque : emoji, nom, durée, lecture et menu des actions. */
@Composable
internal fun ClipRow(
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
