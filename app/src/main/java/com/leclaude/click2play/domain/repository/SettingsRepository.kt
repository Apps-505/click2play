package com.leclaude.click2play.domain.repository

import com.leclaude.click2play.domain.model.ThemeMode
import kotlinx.coroutines.flow.StateFlow

/** Réglages de l'application, communs à tous les widgets. */
interface SettingsRepository {
    val themeMode: StateFlow<ThemeMode>

    fun setThemeMode(mode: ThemeMode)
}
