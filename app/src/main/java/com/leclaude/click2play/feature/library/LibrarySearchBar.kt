package com.leclaude.click2play.feature.library

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.leclaude.click2play.R
import com.leclaude.click2play.domain.library.SortField
import com.leclaude.click2play.ui.components.SearchField

/** Recherche dans la bibliothèque et menu de tri. */
@Composable
internal fun SearchAndSortBar(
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

private fun sortArrow(ascending: Boolean) = if (ascending) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward
