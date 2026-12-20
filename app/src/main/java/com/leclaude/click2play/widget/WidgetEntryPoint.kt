package com.leclaude.click2play.widget

import com.leclaude.click2play.domain.repository.WidgetRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * Accès aux dépendances Hilt depuis Glance, qui n'est pas un composant Android injectable.
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun widgetRepository(): WidgetRepository
}
