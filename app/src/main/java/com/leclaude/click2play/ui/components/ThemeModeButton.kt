package com.leclaude.click2play.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.leclaude.click2play.R
import com.leclaude.click2play.domain.model.ThemeMode

/** Bouton qui montre l'affichage choisi (téléphone, clair, sombre) et permet d'en changer. */
@Composable
fun ThemeModeButton(mode: ThemeMode, onSelect: (ThemeMode) -> Unit, modifier: Modifier = Modifier) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier) {
        IconButton(onClick = { expanded = true }) {
            Icon(mode.icon, contentDescription = stringResource(R.string.theme_title))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            ThemeModeItems(mode) {
                expanded = false
                onSelect(it)
            }
        }
    }
}

/** Les trois choix ; celui en cours est coché. */
@Composable
fun ThemeModeItems(mode: ThemeMode, onSelect: (ThemeMode) -> Unit) {
    ThemeMode.entries.forEach { item ->
        DropdownMenuItem(
            text = { Text(stringResource(item.labelRes)) },
            leadingIcon = { Icon(item.icon, contentDescription = null) },
            trailingIcon = { if (item == mode) Icon(Icons.Rounded.Check, contentDescription = null) },
            onClick = { onSelect(item) },
            modifier = Modifier.semantics { selected = item == mode },
        )
    }
}

private val ThemeMode.icon: ImageVector
    get() = when (this) {
        ThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto
        ThemeMode.LIGHT -> Icons.Rounded.LightMode
        ThemeMode.DARK -> Icons.Rounded.DarkMode
    }

private val ThemeMode.labelRes: Int
    get() = when (this) {
        ThemeMode.SYSTEM -> R.string.theme_system
        ThemeMode.LIGHT -> R.string.theme_light
        ThemeMode.DARK -> R.string.theme_dark
    }
