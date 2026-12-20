package com.leclaude.click2play.domain.repository

import android.net.Uri
import com.leclaude.click2play.domain.model.AudioClip
import kotlinx.coroutines.flow.Flow
import java.io.File

/** Résultat d'un import de plusieurs fichiers. */
data class ImportResult(
    val imported: Int,
    val failed: Int,
)

/** Résultat d'une demande de suppression. */
sealed interface DeleteResult {
    data object Deleted : DeleteResult

    /** Suppression refusée : le fichier est utilisé par ces widgets. */
    data class InUse(
        val widgetNames: List<String>,
    ) : DeleteResult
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

    /** Copie les fichiers désignés dans le stockage privé et les ajoute à la bibliothèque. */
    suspend fun import(uris: List<Uri>): ImportResult

    suspend fun rename(
        id: Long,
        newName: String,
    )

    /** Supprime un fichier, sauf s'il est utilisé par au moins un widget. */
    suspend fun delete(id: Long): DeleteResult

    /**
     * Crée un nouveau clip à partir de la portion [startMs]–[endMs] de [sourceId].
     * L'original est conservé. Le nouveau clip est nommé « Nom (2) », « Nom (3) »…
     *
     * @return le clip créé.
     */
    suspend fun createTrimmedCopy(
        sourceId: Long,
        startMs: Long,
        endMs: Long,
    ): AudioClip
}
