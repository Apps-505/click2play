package com.leclaude.click2play.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.leclaude.click2play.R
import com.leclaude.click2play.core.emoji.Emoji
import com.leclaude.click2play.core.emoji.EmojiCategory
import com.leclaude.click2play.core.emoji.Emojis

/**
 * Choix d'un emoji : par catégorie, ou par une recherche dans tout le catalogue.
 *
 * @param selectedId emoji actuel, mis en évidence.
 * @param onSelect appelé dès l'appui sur un emoji.
 */
@Composable
fun EmojiPickerDialog(selectedId: String?, onDismiss: () -> Unit, onSelect: (String) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.emoji_title)) },
        text = { EmojiPickerContent(selectedId, onSelect) },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@Composable
internal fun EmojiPickerContent(selectedId: String?, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    var search by remember { mutableStateOf("") }
    var category by remember {
        mutableStateOf(selectedId?.let(Emojis::find)?.category ?: EmojiCategory.FACES)
    }
    val emojis = remember(search, category) { Emojis.search(search, category) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SearchField(
            value = search,
            onValueChange = { search = it },
            placeholder = stringResource(R.string.emoji_search_hint),
            modifier = Modifier.fillMaxWidth(),
        )
        // La recherche porte sur toutes les catégories.
        if (search.isBlank()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(EmojiCategory.entries) { item ->
                    FilterChip(
                        selected = item == category,
                        onClick = { category = item },
                        label = { Text(stringResource(item.label)) },
                    )
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(320.dp), contentAlignment = Alignment.Center) {
            if (emojis.isEmpty()) Text(stringResource(R.string.emoji_no_result))
            LazyVerticalGrid(columns = GridCells.Adaptive(52.dp), modifier = Modifier.fillMaxSize()) {
                items(emojis, key = { it.id }) { emoji ->
                    EmojiCell(emoji, selected = emoji.id == selectedId) { onSelect(emoji.id) }
                }
            }
        }
    }
}

@Composable
private fun EmojiCell(emoji: Emoji, selected: Boolean, onClick: () -> Unit) {
    Image(
        painter = painterResource(emoji.drawable),
        contentDescription = emoji.name(LocalConfiguration.current.locales[0]),
        modifier = Modifier
            .aspectRatio(1f)
            .clip(MaterialTheme.shapes.small)
            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(8.dp),
    )
}

private val EmojiCategory.label: Int
    get() = when (this) {
        EmojiCategory.FACES -> R.string.emoji_faces
        EmojiCategory.ACTIVITIES -> R.string.emoji_activities
        EmojiCategory.NATURE -> R.string.emoji_nature
        EmojiCategory.FOOD -> R.string.emoji_food
        EmojiCategory.TRAVEL -> R.string.emoji_travel
        EmojiCategory.OBJECTS -> R.string.emoji_objects
    }
