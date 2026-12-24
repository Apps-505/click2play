package com.leclaude.click2play

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leclaude.click2play.domain.repository.SettingsRepository
import com.leclaude.click2play.ui.NotificationPermissionEffect
import com.leclaude.click2play.ui.navigation.Click2PlayNavHost
import com.leclaude.click2play.ui.theme.setThemedContent
import org.koin.android.ext.android.inject

/** Activité principale : bibliothèque audio et liste des widgets. */
class MainActivity : ComponentActivity() {
    private val settings: SettingsRepository by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setThemedContent(settings.themeMode) {
            val themeMode by settings.themeMode.collectAsStateWithLifecycle()
            NotificationPermissionEffect()
            Click2PlayNavHost(themeMode = themeMode, onThemeModeChange = settings::setThemeMode)
        }
    }
}
