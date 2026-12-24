package com.leclaude.click2play.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.leclaude.click2play.R
import com.leclaude.click2play.domain.repository.DuplicateFile

/** Demande, pour tous les doublons d'un import à la fois, s'il faut les importer quand même. */
@Composable
fun DuplicatesDialog(duplicates: List<DuplicateFile>, onIgnore: () -> Unit, onImport: () -> Unit) {
    AlertDialog(
        onDismissRequest = onIgnore,
        title = { Text(pluralStringResource(R.plurals.duplicates_title, duplicates.size, duplicates.size)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
                duplicates.forEach { Text(label(it)) }
            }
        },
        confirmButton = { TextButton(onClick = onImport) { Text(stringResource(R.string.duplicates_import)) } },
        dismissButton = { TextButton(onClick = onIgnore) { Text(stringResource(R.string.duplicates_ignore)) } },
    )
}

@Composable
private fun label(file: DuplicateFile) = if (file.name == file.existingName) {
    file.name
} else {
    stringResource(R.string.duplicates_renamed, file.name, file.existingName)
}
