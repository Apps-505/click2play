package com.leclaude.click2play.data.repository

import android.util.Log
import androidx.core.net.toUri
import com.leclaude.click2play.core.di.IoDispatcher
import com.leclaude.click2play.core.emoji.Emojis
import com.leclaude.click2play.data.local.dao.AudioClipDao
import com.leclaude.click2play.data.local.entity.AudioClipEntity
import com.leclaude.click2play.data.local.toDomain
import com.leclaude.click2play.data.storage.AppFileStorage
import com.leclaude.click2play.domain.library.CopyNameGenerator
import com.leclaude.click2play.domain.model.AudioClip
import com.leclaude.click2play.domain.repository.AudioLibraryRepository
import com.leclaude.click2play.domain.repository.DeleteResult
import com.leclaude.click2play.domain.repository.DuplicateFile
import com.leclaude.click2play.domain.repository.ImportResult
import com.leclaude.click2play.media.decoder.AudioInspector
import com.leclaude.click2play.media.trim.AudioTrimmer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/**
 * Implémentation de [AudioLibraryRepository] : Room pour les métadonnées,
 * stockage privé pour les fichiers.
 */
class DefaultAudioLibraryRepository
constructor(
    private val dao: AudioClipDao,
    private val storage: AppFileStorage,
    private val inspector: AudioInspector,
    private val trimmer: AudioTrimmer,
    @IoDispatcher private val io: CoroutineDispatcher,
) : AudioLibraryRepository {
    override fun observeClips(): Flow<List<AudioClip>> = dao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun getClip(id: Long): AudioClip? = dao.getById(id)?.toDomain()

    override fun fileOf(clip: AudioClip): File = storage.audioFile(clip.fileName)

    @Suppress("TooGenericExceptionCaught") // Un fichier illisible n'arrête pas les autres.
    override suspend fun import(uris: List<String>, allowDuplicates: Boolean): ImportResult = withContext(io) {
        var imported = 0
        var failed = 0
        val duplicates = mutableListOf<DuplicateFile>()
        for (uri in uris) {
            try {
                val duplicate = importOne(uri, allowDuplicates)
                if (duplicate == null) imported++ else duplicates += duplicate
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Frontière : un fichier illisible ne doit pas interrompre l'import des autres.
                Log.w(TAG, "Import failed for $uri", e)
                failed++
            }
        }
        ImportResult(imported, failed, duplicates)
    }

    /** @return le doublon qui a empêché l'import, ou `null` si le fichier est importé. */
    private suspend fun importOne(address: String, allowDuplicates: Boolean): DuplicateFile? {
        val uri = address.toUri()
        val document = storage.describe(uri)
        val file = storage.copyAudio(uri, storage.extensionOf(document))
        val info = inspector.inspect(file)
        if (info == null) {
            file.delete()
            throw IOException("Not a playable audio file: $uri")
        }
        val displayName =
            document.displayName
                ?.substringBeforeLast('.')
                ?.takeIf { it.isNotBlank() }
                ?: file.nameWithoutExtension
        val existing = if (allowDuplicates) null else findSameContent(file)
        if (existing != null) {
            file.delete()
            return DuplicateFile(address, displayName, existing.displayName)
        }
        dao.insert(
            AudioClipEntity(
                displayName = displayName,
                fileName = file.name,
                mimeType = document.mimeType ?: info.mimeType,
                durationMs = info.durationMs,
                sizeBytes = file.length(),
                importedAtEpochMs = System.currentTimeMillis(),
                emoji = Emojis.random(used = dao.getUsedEmojis().toSet()),
            ),
        )
        return null
    }

    /** La taille, déjà en base, évite de relire toute la bibliothèque. */
    private suspend fun findSameContent(file: File): AudioClipEntity? =
        dao.getBySize(file.length()).firstOrNull { storage.haveSameContent(file, storage.audioFile(it.fileName)) }

    override suspend fun rename(id: Long, newName: String) {
        val name = newName.trim()
        require(name.isNotEmpty()) { "Name must not be blank" }
        dao.rename(id, name)
    }

    override suspend fun setEmoji(id: Long, emojiId: String) {
        requireNotNull(Emojis.find(emojiId)) { "Unknown emoji $emojiId" }
        dao.setEmoji(id, emojiId)
    }

    override suspend fun assignMissingEmojis() {
        val used = dao.getUsedEmojis().toMutableSet()
        for (id in dao.getIdsWithoutEmoji()) {
            val emoji = Emojis.random(used)
            used += emoji
            dao.setEmoji(id, emoji)
        }
    }

    override suspend fun delete(id: Long): DeleteResult = withContext(io) {
        val entity = dao.getById(id) ?: return@withContext DeleteResult.Deleted
        val users = dao.getWidgetNamesUsing(id)
        if (users.isNotEmpty()) return@withContext DeleteResult.InUse(users)
        dao.delete(entity)
        storage.deleteAudio(entity.fileName)
        DeleteResult.Deleted
    }

    override suspend fun suggestCopyName(sourceId: Long): String =
        CopyNameGenerator.nextName(requireClip(sourceId).displayName, dao.getAllNames())

    private suspend fun requireClip(id: Long): AudioClipEntity = requireNotNull(dao.getById(id)) { "Unknown clip $id" }

    override suspend fun createTrimmedCopy(sourceId: Long, startMs: Long, endMs: Long, name: String): AudioClip =
        withContext(io) {
            val displayName = name.trim()
            require(displayName.isNotEmpty()) { "Name must not be blank" }
            val source = requireClip(sourceId)
            val (file, output) =
                trimmer.trim(
                    source = storage.audioFile(source.fileName),
                    startMs = startMs,
                    endMs = endMs,
                    newFile = storage::newAudioFile,
                )
            val info = inspector.inspect(file)
            if (info == null) {
                file.delete()
                throw IOException("Trimmed file is not playable")
            }
            val entity =
                AudioClipEntity(
                    displayName = displayName,
                    fileName = file.name,
                    mimeType = output.mimeType,
                    durationMs = info.durationMs,
                    sizeBytes = file.length(),
                    importedAtEpochMs = System.currentTimeMillis(),
                    emoji = source.emoji,
                )
            entity.copy(id = dao.insert(entity)).toDomain()
        }

    private companion object {
        const val TAG = "AudioLibraryRepo"
    }
}
