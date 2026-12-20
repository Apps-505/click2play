package com.leclaude.click2play.feature.widgets

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leclaude.click2play.R
import com.leclaude.click2play.ui.components.WidgetPreview

/**
 * Liste des widgets posés ; un appui ouvre leur configuration.
 *
 * @param onEditWidget ouvre l'écran de configuration du widget donné.
 */
@Composable
fun WidgetsRoute(
    contentPadding: PaddingValues,
    onEditWidget: (appWidgetId: Int) -> Unit,
    viewModel: WidgetsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val widgets = state.widgets

    Box(Modifier.fillMaxSize().padding(contentPadding)) {
        when {
            widgets == null -> CircularProgressIndicator(Modifier.align(Alignment.Center))
            widgets.isEmpty() ->
                Text(
                    text = stringResource(R.string.widgets_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.Center).padding(32.dp),
                )

            else ->
                LazyColumn(Modifier.fillMaxSize()) {
                    items(widgets, key = { it.appWidgetId }) { widget ->
                        ListItem(
                            modifier = Modifier.clickable { onEditWidget(widget.appWidgetId) },
                            leadingContent = {
                                WidgetPreview(
                                    name = widget.name,
                                    backgroundArgb = widget.backgroundColorArgb,
                                    iconFile = viewModel.iconFile(widget.icon),
                                    shape = widget.shape,
                                    size = 56.dp,
                                    showName = false,
                                )
                            },
                            headlineContent = { Text(widget.displayName) },
                            supportingContent = {
                                Text(
                                    pluralStringResource(
                                        R.plurals.widget_clip_count,
                                        widget.clipCount,
                                        widget.clipCount,
                                    ),
                                )
                            },
                            trailingContent = {
                                Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.action_edit))
                            },
                        )
                        HorizontalDivider()
                    }
                }
        }
    }
}
