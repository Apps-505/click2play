package com.leclaude.click2play.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.leclaude.click2play.R

/** Page publique, exigée par le Play Store : ne pas déplacer `PRIVACY.md` sans changer cette adresse. */
const val PRIVACY_URL = "https://github.com/Apps-505/click2play/blob/main/PRIVACY.md"

/** Bouton qui ouvre « À propos ». */
@Composable
fun AboutButton(modifier: Modifier = Modifier) {
    var open by rememberSaveable { mutableStateOf(false) }
    IconButton(onClick = { open = true }, modifier = modifier) {
        Icon(Icons.Outlined.Info, contentDescription = stringResource(R.string.about))
    }
    if (open) {
        val context = LocalContext.current
        val version = context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
        AboutDialog(version, onDismiss = { open = false })
    }
}

/** À propos : version, licences des composants utilisés, politique de confidentialité et signalement d'un problème. */
@Composable
fun AboutDialog(version: String, onDismiss: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    var reporting by rememberSaveable { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.about)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.about_version, version))
                Text(stringResource(R.string.about_licenses_title), style = MaterialTheme.typography.titleSmall)
                Text(stringResource(R.string.about_licenses), style = MaterialTheme.typography.bodySmall)
                OutlinedButton(onClick = { reporting = true }, Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.report_problem))
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_ok)) } },
        dismissButton = {
            TextButton(
                onClick = { uriHandler.tryOpen(PRIVACY_URL) },
            ) { Text(stringResource(R.string.about_privacy)) }
        },
    )
    if (reporting) ReportProblemDialog(version, onDismiss = { reporting = false })
}
