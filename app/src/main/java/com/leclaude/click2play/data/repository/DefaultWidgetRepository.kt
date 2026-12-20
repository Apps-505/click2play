package com.leclaude.click2play.data.repository

import android.net.Uri
import com.leclaude.click2play.core.di.IoDispatcher
import com.leclaude.click2play.data.local.dao.WidgetDao
import com.leclaude.click2play.data.local.toDomain
import com.leclaude.click2play.data.local.toEntity
import com.leclaude.click2play.data.storage.AppFileStorage
import com.leclaude.click2play.domain.model.AudioClip
import com.leclaude.click2play.domain.model.WidgetIcon
import com.leclaude.click2play.domain.model.WidgetSettings
import com.leclaude.click2play.domain.model.WidgetSummary
import com.leclaude.click2play.domain.repository.WidgetRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implémentation de [WidgetRepository] basée sur Room et le stockage privé.
 */
@Singleton
class DefaultWidgetRepository
    @Inject
    constructor(
        private val dao: WidgetDao,
        private val storage: AppFileStorage,
        @IoDispatcher private val io: CoroutineDispatcher,
    ) : WidgetRepository {
        override fun observeSummaries(): Flow<List<WidgetSummary>> =
            dao.observeAllWithCount().map { list ->
                list.map { it.toDomain() }.sortedBy { it.displayName.lowercase() }
            }

        override fun observeSettings(appWidgetId: Int): Flow<WidgetSettings?> =
            combine(dao.observe(appWidgetId), dao.observePlaylist(appWidgetId)) { widget, playlist ->
                widget?.toDomain(playlist.map { it.toDomain() })
            }

        override suspend fun getSettings(appWidgetId: Int): WidgetSettings? {
            val widget = dao.get(appWidgetId) ?: return null
            return widget.toDomain(getPlaylist(appWidgetId))
        }

        override suspend fun getPlaylist(appWidgetId: Int): List<AudioClip> =
            dao.getPlaylist(appWidgetId).map { it.toDomain() }

        override suspend fun save(settings: WidgetSettings) =
            withContext(io) {
                require(settings.playlist.isNotEmpty()) { "Playlist must not be empty" }
                val previousIcon = dao.get(settings.appWidgetId)?.iconFileName
                dao.replace(settings.toEntity(), settings.playlist.map { it.id })
                // L'ancienne icône personnalisée n'est plus référencée : on libère le fichier.
                if (previousIcon != null && previousIcon != (settings.icon as? WidgetIcon.Custom)?.fileName) {
                    deleteIconIfUnused(previousIcon)
                }
            }

        override suspend fun delete(appWidgetIds: Collection<Int>) =
            withContext(io) {
                if (appWidgetIds.isEmpty()) return@withContext
                val icons = dao.getAll(appWidgetIds).mapNotNull { it.iconFileName }
                dao.delete(appWidgetIds)
                icons.forEach { deleteIconIfUnused(it) }
            }

        override suspend fun deleteAllExcept(activeAppWidgetIds: Collection<Int>) =
            withContext(io) {
                val orphans = dao.getAllExcept(activeAppWidgetIds).map { it.appWidgetId }
                delete(orphans)
            }

        override suspend fun importIcon(uri: Uri): WidgetIcon.Custom =
            withContext(io) {
                WidgetIcon.Custom(storage.importIcon(uri).name)
            }

        override suspend fun deleteIconFile(icon: WidgetIcon.Custom) =
            withContext(io) {
                deleteIconIfUnused(icon.fileName)
            }

        override fun fileOf(icon: WidgetIcon.Custom): File = storage.iconFile(icon.fileName)

        private suspend fun deleteIconIfUnused(fileName: String) {
            if (dao.countIconUsages(fileName) == 0) storage.deleteIcon(fileName)
        }
    }
