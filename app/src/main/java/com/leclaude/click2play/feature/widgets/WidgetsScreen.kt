package com.leclaude.click2play.feature.widgets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leclaude.click2play.R
import com.leclaude.click2play.domain.model.WidgetIcon
import com.leclaude.click2play.domain.model.WidgetSummary
import com.leclaude.click2play.ui.components.EmptyState
import com.leclaude.click2play.ui.components.WidgetPreview
import org.koin.compose.viewmodel.koinViewModel
import java.io.File

/**
 * Widgets posés, comme sur l'écran d'accueil ; un appui ouvre leur configuration.
 *
 * @param onEditWidget ouvre l'écran de configuration du widget donné.
 */
@Composable
fun WidgetsRoute(
    contentPadding: PaddingValues,
    onEditWidget: (appWidgetId: Int) -> Unit,
    viewModel: WidgetsViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    WidgetsScreen(state, contentPadding, viewModel::iconFile, onEditWidget)
}

@Composable
fun WidgetsScreen(
    state: WidgetsUiState,
    contentPadding: PaddingValues,
    iconFile: (WidgetIcon) -> File?,
    onEditWidget: (appWidgetId: Int) -> Unit,
) {
    val widgets = state.widgets
    Box(Modifier.fillMaxSize().padding(contentPadding)) {
        when {
            widgets == null -> CircularProgressIndicator(Modifier.align(Alignment.Center))

            widgets.isEmpty() ->
                EmptyState(stringResource(R.string.widgets_empty_title), stringResource(R.string.widgets_empty))

            else ->
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(150.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(widgets, key = { it.appWidgetId }) { widget ->
                        WidgetCard(widget, iconFile(widget.icon)) { onEditWidget(widget.appWidgetId) }
                    }
                }
        }
    }
}

@Composable
private fun WidgetCard(widget: WidgetSummary, iconFile: File?, onEdit: () -> Unit) {
    val editLabel = stringResource(R.string.action_edit)
    Card(
        onClick = onEdit,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.semantics { onClick(label = editLabel, action = null) },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            WidgetPreview(
                name = widget.name,
                backgroundArgb = widget.backgroundColorArgb,
                iconFile = iconFile,
                emojiId = (widget.icon as? WidgetIcon.Emoji)?.id,
                size = 88.dp,
                showName = false,
            )
            Text(
                widget.displayName,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 12.dp),
            )
            Text(
                pluralStringResource(R.plurals.widget_clip_count, widget.clipCount, widget.clipCount),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
