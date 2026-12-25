package com.leclaude.click2play.media.playback

import java.io.File

/**
 * Endroit de la playlist où en est le son.
 *
 * @property durationMs durée réelle du fichier, si le lecteur la connaît.
 */
data class TrackPosition(val index: Int, val positionMs: Int, val durationMs: Long? = null)

/** Lit une liste de fichiers à la suite. À utiliser depuis le thread principal. */
interface PlaylistPlayer {
    /** Appelé après le dernier fichier. */
    var onEnded: () -> Unit

    /** `null` si rien n'est chargé. */
    val position: TrackPosition?

    /** Vrai si le son avance ; faux pendant un chargement ou une pause. */
    val isPlaying: Boolean

    /** Lit [files] depuis le fichier [startIndex], à [startMs]. Un fichier illisible est sauté. */
    fun play(files: List<File>, startIndex: Int, startMs: Int)

    /** @return vrai si une lecture était en cours ou en chargement. */
    fun pause(): Boolean

    fun resume()

    /** Arrête la lecture ; [onEnded] n'est pas appelé. */
    fun stop()

    /** Libère le lecteur, qui n'est plus utilisable. */
    fun release()
}
