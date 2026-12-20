package com.leclaude.click2play.domain.repository

import android.net.Uri
import com.leclaude.click2play.domain.model.AudioClip
import com.leclaude.click2play.domain.model.WidgetIcon
import com.leclaude.click2play.domain.model.WidgetSettings
import com.leclaude.click2play.domain.model.WidgetSummary
import kotlinx.coroutines.flow.Flow
import java.io.File

/**
 * Accès aux configurations des widgets.
 */
interface WidgetRepository {

    fun observeSummaries(): Flow<List<WidgetSummary>>

    /** Observe un widget ; émet `null` tant qu'il n'est pas configuré. */
    fun observeSettings(appWidgetId: Int): Flow<WidgetSettings?>

    suspend fun getSettings(appWidgetId: Int): WidgetSettings?

    /** Playlist d'un widget, dans l'ordre de lecture. */
    suspend fun getPlaylist(appWidgetId: Int): List<AudioClip>

    /** Enregistre (crée ou remplace) la configuration et la playlist d'un widget. */
    suspend fun save(settings: WidgetSettings)

    /** Supprime la configuration des widgets retirés de l'écran d'accueil. */
    suspend fun delete(appWidgetIds: Collection<Int>)

    /** Supprime les configurations dont le widget n'existe plus. */
    suspend fun deleteAllExcept(activeAppWidgetIds: Collection<Int>)

    /**
     * Importe une image comme icône personnalisée (réduite et copiée en privé).
     *
     * @return l'icône créée.
     */
    suspend fun importIcon(uri: Uri): WidgetIcon.Custom

    /** Supprime le fichier d'une icône personnalisée qui n'est plus utilisée. */
    suspend fun deleteIconFile(icon: WidgetIcon.Custom)

    fun fileOf(icon: WidgetIcon.Custom): File
}
