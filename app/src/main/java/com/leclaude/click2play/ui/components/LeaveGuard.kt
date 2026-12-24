package com.leclaude.click2play.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.leclaude.click2play.R

/**
 * Demande confirmation avant de quitter un écran dont les changements ne sont pas enregistrés,
 * par le bouton de l'écran comme par le retour d'Android.
 *
 * @param hasChanges faux : l'écran se quitte sans question.
 * @param onLeave quitte l'écran.
 * @return action à donner au bouton qui quitte l'écran.
 */
@Composable
fun leaveGuard(hasChanges: Boolean, onLeave: () -> Unit): () -> Unit {
    var asking by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = hasChanges) { asking = true }
    if (asking) {
        DiscardChangesDialog(
            onStay = { asking = false },
            onDiscard = {
                asking = false
                onLeave()
            },
        )
    }
    return { if (hasChanges) asking = true else onLeave() }
}

@Composable
fun DiscardChangesDialog(onStay: () -> Unit, onDiscard: () -> Unit) {
    AlertDialog(
        onDismissRequest = onStay,
        title = { Text(stringResource(R.string.discard_title)) },
        text = { Text(stringResource(R.string.discard_message)) },
        confirmButton = { TextButton(onClick = onDiscard) { Text(stringResource(R.string.action_discard)) } },
        dismissButton = { TextButton(onClick = onStay) { Text(stringResource(R.string.action_stay)) } },
    )
}
