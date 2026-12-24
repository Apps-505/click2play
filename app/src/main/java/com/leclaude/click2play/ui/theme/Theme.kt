package com.leclaude.click2play.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(primary = Color(0xFF3949AB), secondary = Color(0xFF8E24AA))
private val DarkColors = darkColorScheme(primary = Color(0xFF9FA8DA), secondary = Color(0xFFCE93D8))

/**
 * Thème Material 3 de l'application, accordé au logo bleu-violet. Les couleurs dynamiques
 * d'Android (tirées du fond d'écran) ne sont pas utilisées (ADR 0014).
 */
@Composable
fun Click2PlayTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (darkTheme) DarkColors else LightColors, content = content)
}
