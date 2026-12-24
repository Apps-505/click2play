package com.leclaude.click2play.data.repository

import android.content.Context
import androidx.core.content.edit
import com.leclaude.click2play.domain.model.ThemeMode
import com.leclaude.click2play.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Réglages rangés dans les `SharedPreferences` : lus sans attente au lancement,
 * l'application s'ouvre donc directement dans le bon affichage.
 */
class DefaultSettingsRepository(context: Context) : SettingsRepository {
    private val preferences = context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)
    private val _themeMode = MutableStateFlow(readThemeMode())

    override val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    override fun setThemeMode(mode: ThemeMode) {
        _themeMode.value = mode
        preferences.edit { putString(KEY_THEME_MODE, mode.name) }
    }

    /** Réglage absent ou inconnu : comme le téléphone. */
    private fun readThemeMode(): ThemeMode {
        val name = preferences.getString(KEY_THEME_MODE, null)
        return ThemeMode.entries.firstOrNull { it.name == name } ?: ThemeMode.SYSTEM
    }

    private companion object {
        const val FILE_NAME = "settings"
        const val KEY_THEME_MODE = "theme_mode"
    }
}
