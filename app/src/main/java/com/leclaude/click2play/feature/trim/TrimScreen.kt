package com.leclaude.click2play.feature.trim

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leclaude.click2play.R
import com.leclaude.click2play.core.util.DurationFormat
import com.leclaude.click2play.ui.components.NameDialog
import com.leclaude.click2play.ui.components.leaveGuard
import org.koin.compose.viewmodel.koinViewModel

/**
 * Écran de découpage : on choisit début et fin sur la forme d'onde, puis on
 * enregistre l'extrait comme nouveau fichier de la bibliothèque.
 */
@Composable
fun TrimRoute(onBack: () -> Unit, onSaved: (newName: String) -> Unit, viewModel: TrimViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val resources = LocalResources.current

    LaunchedEffect(viewModel) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                is TrimEvent.Saved -> onSaved(event.newName)
                TrimEvent.SaveFailed -> snackbarHostState.showSnackbar(resources.getString(R.string.trim_failed))
            }
        }
    }
    DisposableEffect(Unit) { onDispose { viewModel.stopPlayback() } }

    TrimScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        onBack = leaveGuard(state.hasChanges, onBack),
        onHandleMove = viewModel::onHandleMove,
        onNudge = viewModel::onNudge,
        onTogglePlay = viewModel::onTogglePlay,
        onSaveClick = viewModel::onSaveClick,
    )
    state.suggestedName?.let { name ->
        NameDialog(
            title = stringResource(R.string.trim_name_title),
            initialName = name,
            onDismiss = viewModel::onSaveCancel,
            onConfirm = viewModel::onSave,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrimScreen(
    state: TrimUiState,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onHandleMove: (TrimHandle, Float) -> Unit,
    onNudge: (TrimHandle, Long) -> Unit,
    onTogglePlay: () -> Unit,
    onSaveClick: () -> Unit,
) {
    val duration = state.clip?.durationMs ?: 0L
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        state.clip?.displayName ?: stringResource(R.string.action_trim),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(stringResource(R.string.trim_instructions), style = MaterialTheme.typography.bodyMedium)

            Box(Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) {
                when {
                    state.peaks != null ->
                        WaveformSelector(
                            peaks = state.peaks,
                            start = TrimSelection.msToFraction(state.startMs, duration),
                            end = TrimSelection.msToFraction(state.endMs, duration),
                            playhead = state.playheadMs?.let { TrimSelection.msToFraction(it, duration) },
                            onHandleMove = onHandleMove,
                            contentDescription = stringResource(R.string.trim_waveform_description),
                        )

                    state.waveformFailed -> Text(stringResource(R.string.trim_waveform_failed))

                    else -> CircularProgressIndicator()
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                val enabled = state.clip != null && !state.isSaving
                AdjustableTime(stringResource(R.string.trim_start), state.startMs, enabled) { delta ->
                    onNudge(TrimHandle.START, delta)
                }
                LabeledTime(stringResource(R.string.trim_length), state.selectionMs)
                AdjustableTime(stringResource(R.string.trim_end), state.endMs, enabled) { delta ->
                    onNudge(TrimHandle.END, delta)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                FilledTonalButton(
                    onClick = onTogglePlay,
                    enabled = state.clip != null && !state.isSaving,
                    modifier = Modifier.weight(1f),
                ) {
                    val playing = state.playheadMs != null
                    Icon(
                        if (playing) rememberVectorPainter(Icons.Rounded.Stop) else painterResource(R.drawable.ic_play),
                        contentDescription = null,
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(stringResource(if (playing) R.string.action_stop else R.string.trim_play_selection))
                }
                FilledIconButton(onClick = onSaveClick, enabled = state.canSave) {
                    if (state.isSaving) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.Save, contentDescription = stringResource(R.string.trim_save_copy))
                    }
                }
            }
        }
    }
}

/** Temps affiché avec deux boutons −0,1 s / +0,1 s pour l'ajuster finement. */
@Composable
private fun AdjustableTime(label: String, ms: Long, enabled: Boolean, onNudge: (Long) -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        LabeledTime(label, ms)
        Row {
            OutlinedIconButton(onClick = { onNudge(-TrimViewModel.NUDGE_STEP_MS) }, enabled = enabled) {
                Icon(Icons.Rounded.Remove, contentDescription = stringResource(R.string.trim_nudge_earlier))
            }
            OutlinedIconButton(onClick = { onNudge(TrimViewModel.NUDGE_STEP_MS) }, enabled = enabled) {
                Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.trim_nudge_later))
            }
        }
    }
}

@Composable
private fun LabeledTime(label: String, ms: Long) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(DurationFormat.precise(ms), style = MaterialTheme.typography.titleMedium)
    }
}
