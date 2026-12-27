package com.leclaude.click2play.ui.components

import android.os.Build
import android.util.Log
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.leclaude.click2play.R
import com.leclaude.click2play.core.ProblemReport

/** Ouvre [uri] ; renvoie faux si aucune application du téléphone ne le peut. */
internal fun UriHandler.tryOpen(uri: String): Boolean = try {
    openUri(uri)
    true
} catch (e: IllegalArgumentException) {
    Log.w("UriHandler", "No app for this link", e)
    false
}

/** Modèle du téléphone et version d'Android, joints au signalement. */
private val deviceName get() = "${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE}"

/** Signaler un problème : par e-mail ou sur GitHub, avec la version et le téléphone déjà remplis. */
@Composable
fun ReportProblemDialog(version: String, onDismiss: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    var noApp by rememberSaveable { mutableStateOf(false) }

    fun open(uri: String) {
        if (uriHandler.tryOpen(uri)) onDismiss() else noApp = true
    }
    val subject = stringResource(R.string.report_email_subject, version)
    val body = stringResource(R.string.report_email_body, version, deviceName)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.report_problem)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.report_text))
                if (noApp) {
                    SelectionContainer {
                        Text(
                            stringResource(R.string.report_no_app, ProblemReport.EMAIL),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                Button(onClick = { open(ProblemReport.emailUri(subject, body)) }, Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.report_by_email))
                }
                OutlinedButton(
                    onClick = { open(ProblemReport.issueUri(version, deviceName)) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.report_on_github)) }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}
