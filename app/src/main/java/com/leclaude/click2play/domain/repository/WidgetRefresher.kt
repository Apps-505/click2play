package com.leclaude.click2play.domain.repository

/**
 * Demande le redessin des widgets sur l'écran d'accueil après une modification.
 *
 * Interface du domaine : les ViewModels n'ont pas à connaître Glance.
 */
interface WidgetRefresher {
    suspend fun refresh(appWidgetId: Int)

    /** Identifiants des widgets Click2Play actuellement posés. */
    fun activeWidgetIds(): List<Int>
}
