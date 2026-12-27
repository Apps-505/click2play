package com.leclaude.click2play.testing

import com.leclaude.click2play.domain.model.AudioClip
import com.leclaude.click2play.domain.repository.AudioLibraryRepository
import com.leclaude.click2play.domain.repository.DeleteResult
import com.leclaude.click2play.domain.repository.DuplicateFile
import com.leclaude.click2play.domain.repository.ImportResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import java.io.File

/** Bibliothèque en mémoire pour les tests de ViewModel. */
class FakeAudioLibraryRepository(initial: List<AudioClip> = emptyList()) : AudioLibraryRepository {
    val clips = MutableStateFlow(initial)

    /** Fait échouer toutes les modifications. */
    var failing = false

    /** clipId → noms des widgets qui l'utilisent. */
    var usages: Map<Long, List<String>> = emptyMap()

    /** Découpages demandés : clip source, début, fin. */
    val trims = mutableListOf<Triple<Long, Long, Long>>()

    /** Si renseignée, le découpage échoue avec cette erreur. */
    var trimError: Exception? = null

    override fun observeClips(): Flow<List<AudioClip>> = clips

    override suspend fun getClip(id: Long) = clips.value.firstOrNull { it.id == id }

    override fun fileOf(clip: AudioClip) = File(clip.fileName)

    /** Fichiers dont le contenu est déjà dans la bibliothèque. */
    var duplicates: List<DuplicateFile> = emptyList()

    override suspend fun import(uris: List<String>, allowDuplicates: Boolean): ImportResult {
        checkWritable()
        val found = if (allowDuplicates) emptyList() else duplicates.filter { it.uri in uris }
        return ImportResult(imported = uris.size - found.size, failed = 0, duplicates = found)
    }

    override suspend fun rename(id: Long, newName: String) {
        checkWritable()
        clips.update { list ->
            list.map { if (it.id == id) it.copy(displayName = newName) else it }
        }
    }

    override suspend fun setEmoji(id: Long, emojiId: String) {
        checkWritable()
        clips.update { list ->
            list.map { if (it.id == id) it.copy(emoji = emojiId) else it }
        }
    }

    override suspend fun assignMissingEmojis() = Unit

    override suspend fun delete(id: Long): DeleteResult {
        checkWritable()
        usages[id]?.takeIf { it.isNotEmpty() }?.let { return DeleteResult.InUse(it) }
        clips.update { list -> list.filterNot { it.id == id } }
        return DeleteResult.Deleted
    }

    override suspend fun suggestCopyName(sourceId: Long): String {
        checkWritable()
        return "${checkNotNull(getClip(sourceId)).displayName} (2)"
    }

    override suspend fun createTrimmedCopy(sourceId: Long, startMs: Long, endMs: Long, name: String): AudioClip {
        trimError?.let { throw it }
        trims += Triple(sourceId, startMs, endMs)
        val source = checkNotNull(getClip(sourceId))
        return source.copy(id = sourceId + 1, displayName = name, durationMs = endMs - startMs)
    }

    private fun checkWritable() = check(!failing) { "Modification refusée par le test" }
}
