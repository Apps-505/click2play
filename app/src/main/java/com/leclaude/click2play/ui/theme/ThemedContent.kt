package com.leclaude.click2play.ui.theme

import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leclaude.click2play.domain.model.ThemeMode
import kotlinx.coroutines.flow.StateFlow

/**
 * Affiche [content] sur tout l'écran, en clair ou en sombre selon [themeMode].
 * Les barres du système suivent ce choix : leurs icônes restent lisibles même s'il
 * diffère du réglage du téléphone.
 */
fun ComponentActivity.setThemedContent(themeMode: StateFlow<ThemeMode>, content: @Composable () -> Unit) {
    setContent {
        val mode by themeMode.collectAsStateWithLifecycle()
        val dark = mode.isDark(isSystemInDarkTheme())
        DisposableEffect(dark) {
            enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
                navigationBarStyle = SystemBarStyle.auto(LIGHT_SCRIM, DARK_SCRIM) { dark },
            )
            onDispose {}
        }
        Click2PlayTheme(darkTheme = dark, content = content)
    }
}

// Voiles par défaut d'Android derrière la barre de navigation à trois boutons.
private val LIGHT_SCRIM = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
private val DARK_SCRIM = Color.argb(0x80, 0x1b, 0x1b, 0x1b)
