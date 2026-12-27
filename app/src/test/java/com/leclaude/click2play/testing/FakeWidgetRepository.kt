package com.leclaude.click2play.testing

import android.net.Uri
import com.leclaude.click2play.domain.model.WidgetIcon
import com.leclaude.click2play.domain.model.WidgetSettings
import com.leclaude.click2play.domain.model.WidgetSummary
import com.leclaude.click2play.domain.repository.WidgetRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.io.File

/** Configurations de widgets en mémoire. */
class FakeWidgetRepository(vararg initial: WidgetSettings) : WidgetRepository {
    val settings = MutableStateFlow(initial.associateBy { it.appWidgetId })

    override fun observeSummaries(): Flow<List<WidgetSummary>> = settings.map { all ->
        all.values.map {
            WidgetSummary(
                appWidgetId = it.appWidgetId,
                name = it.name,
                icon = it.icon,
                backgroundColorArgb = it.backgroundColorArgb,
                clipCount = it.playlist.size,
                firstClipName = it.playlist.firstOrNull()?.displayName,
            )
        }
    }

    override fun observeSettings(appWidgetId: Int): Flow<WidgetSettings?> = settings.map { it[appWidgetId] }

    override suspend fun getSettings(appWidgetId: Int) = settings.value[appWidgetId]

    override suspend fun getPlaylist(appWidgetId: Int) = settings.value[appWidgetId]?.playlist.orEmpty()

    override suspend fun save(settings: WidgetSettings) = this.settings.update {
        it + (settings.appWidgetId to settings)
    }

    override suspend fun delete(appWidgetIds: Collection<Int>) = settings.update { it - appWidgetIds.toSet() }

    override suspend fun deleteAllExcept(activeAppWidgetIds: Collection<Int>) = settings.update { all ->
        all.filterKeys { it in activeAppWidgetIds }
    }

    /** Dossier des images importées. */
    var iconsDir = File("")

    override suspend fun importIcon(uri: Uri) = WidgetIcon.Custom("icon.png")

    override suspend fun deleteIconFile(icon: WidgetIcon.Custom) = Unit

    override fun fileOf(icon: WidgetIcon.Custom) = File(iconsDir, icon.fileName)
}
