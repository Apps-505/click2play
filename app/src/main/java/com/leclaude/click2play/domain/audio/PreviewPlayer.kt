package com.leclaude.click2play.domain.audio

import kotlinx.coroutines.flow.StateFlow
import java.io.File

/** État de l'aperçu : clé de l'élément en cours d'écoute, ou `null`. */
typealias PreviewKey = Any

/**
 * Lecteur d'aperçu utilisé dans l'application (bibliothèque, découpage).
 *
 * Interface du domaine : les ViewModels n'ont pas à connaître le lecteur d'Android.
 * Une seule écoute à la fois ; à libérer avec [release] (ex. `ViewModel.onCleared`).
 */
interface PreviewPlayer {
    /** Clé de l'élément en cours d'écoute. */
    val playing: StateFlow<PreviewKey?>

    /** Position de lecture en ms (0 si rien n'est lu). */
    val positionMs: Long

    /**
     * Lit [file] à partir de [startMs].
     *
     * @param key identifie l'élément lu (ex. l'id du clip).
     */
    fun play(key: PreviewKey, file: File, startMs: Long = 0)

    fun stop()

    fun release()
}
