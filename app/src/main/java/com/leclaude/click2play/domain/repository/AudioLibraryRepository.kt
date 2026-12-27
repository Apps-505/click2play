package com.leclaude.click2play.domain.repository

import com.leclaude.click2play.domain.model.AudioClip
import kotlinx.coroutines.flow.Flow
import java.io.File

/**
 * Fichier choisi à l'import dont le contenu est déjà dans la bibliothèque.
 *
 * @property uri adresse du fichier choisi (`content://…`).
 * @property name nom du fichier choisi.
 * @property existingName nom, dans la bibliothèque, du fichier de même contenu.
 */
data class DuplicateFile(val uri: String, val name: String, val existingName: String)

/**
 * Résultat d'un import de plusieurs fichiers.
 *
 * @property duplicates fichiers non importés, à proposer à l'utilisateur.
 */
data class ImportResult(val imported: Int, val failed: Int, val duplicates: List<DuplicateFile> = emptyList())

/** Résultat d'une demande de suppression. */
sealed interface DeleteResult {
    data object Deleted : DeleteResult

    /** Suppression refusée : le fichier est utilisé par ces widgets. */
    data class InUse(val widgetNames: List<String>) : DeleteResult
}

/**
 * Accès à la bibliothèque de fichiers audio importés.
 */
interface AudioLibraryRepository {
    /** Observe tous les fichiers de la bibliothèque. */
    fun observeClips(): Flow<List<AudioClip>>

    suspend fun getClip(id: Long): AudioClip?

    /** Fichier physique correspondant à un clip. */
    fun fileOf(clip: AudioClip): File

    /**
     * Copie les fichiers désignés par leur adresse dans le stockage privé et les ajoute à la bibliothèque.
     *
     * @param allowDuplicates faux : un fichier de contenu déjà présent n'est pas importé,
     * mais signalé dans le résultat.
     */
    suspend fun import(uris: List<String>, allowDuplicates: Boolean = false): ImportResult

    suspend fun rename(id: Long, newName: String)

    /** Change l'emoji d'un son ; [emojiId] vient du catalogue. */
    suspend fun setEmoji(id: Long, emojiId: String)

    /** Donne un emoji au hasard aux sons qui n'en ont pas (importés avant la 1.5.0). */
    suspend fun assignMissingEmojis()

    /** Supprime un fichier, sauf s'il est utilisé par au moins un widget. */
    suspend fun delete(id: Long): DeleteResult

    /** Nom proposé pour une copie de [sourceId] : « Nom (2) », « Nom (3) »… */
    suspend fun suggestCopyName(sourceId: Long): String

    /**
     * Crée un nouveau clip à partir de la portion [startMs]–[endMs] de [sourceId].
     * L'original est conservé, et son emoji repris.
     *
     * @param name nom du nouveau clip, non vide ; voir [suggestCopyName].
     * @return le clip créé.
     */
    suspend fun createTrimmedCopy(sourceId: Long, startMs: Long, endMs: Long, name: String): AudioClip
}
