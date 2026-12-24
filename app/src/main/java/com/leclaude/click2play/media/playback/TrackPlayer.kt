package com.leclaude.click2play.media.playback

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Log
import com.leclaude.click2play.core.util.releaseQuietly
import java.io.File

/**
 * Lit un fichier et prépare le suivant pendant ce temps, pour les enchaîner sans coupure.
 *
 * À utiliser depuis le thread principal. Aucun rappel n'arrive après [release].
 *
 * @property onEnded fichier terminé ou illisible : c'est à l'appelant de lancer le suivant avec [play].
 */
class TrackPlayer(private val attributes: AudioAttributes, private val onEnded: () -> Unit) {
    private class Track(val file: File, val player: MediaPlayer, val startMs: Int) {
        var isReady = false
    }

    private var current: Track? = null
    private var next: Track? = null
    private var upcoming: File? = null

    val positionMs: Int? get() = runCatching { current?.player?.currentPosition }.getOrNull()

    val isPlaying: Boolean get() = runCatching { current?.player?.isPlaying }.getOrNull() == true

    /** Lit [file] à partir de [startMs] ; [upcoming] est le fichier à préparer pour la suite. */
    fun play(file: File, startMs: Int, upcoming: File?) {
        val prepared = next?.takeIf { it.isReady && it.file == file && startMs == 0 }
        if (prepared != null) next = null
        release()
        this.upcoming = upcoming
        if (prepared == null) {
            current = open(file, startMs)
            if (current == null) onEnded()
        } else {
            current = prepared
            start(prepared)
        }
    }

    /** @return vrai si un son jouait. */
    fun pause(): Boolean {
        if (!isPlaying) return false
        current?.player?.pause()
        return true
    }

    fun resume() {
        current?.takeIf { it.isReady }?.player?.start()
    }

    fun release() {
        current?.let { release(it.player) }
        current = null
        next?.let { release(it.player) }
        next = null
    }

    private fun start(track: Track) {
        // Android a déjà lancé un fichier enchaîné ; l'appel est alors sans effet.
        track.player.start()
        next = upcoming?.let { open(it, startMs = 0) }
    }

    @Suppress("TooGenericExceptionCaught")
    private fun open(file: File, startMs: Int): Track? {
        val player = MediaPlayer()
        val track = Track(file, player, startMs)
        return try {
            player.setAudioAttributes(attributes)
            player.setDataSource(file.absolutePath)
            player.setOnPreparedListener { onPrepared(track) }
            player.setOnCompletionListener { if (track === current) onEnded() }
            player.setOnErrorListener { _, what, extra ->
                Log.w(TAG, "Playback error $what/$extra on ${file.name}")
                onError(track)
                true
            }
            player.prepareAsync()
            track
        } catch (e: Exception) {
            // Frontière : MediaPlayer peut lever plusieurs types d'exceptions ; un fichier illisible est sauté.
            Log.w(TAG, "Cannot play ${file.name}", e)
            release(player)
            null
        }
    }

    private fun onPrepared(track: Track) {
        track.isReady = true
        if (track === current) {
            if (track.startMs > 0) track.player.seekTo(track.startMs.toLong(), MediaPlayer.SEEK_CLOSEST)
            start(track)
        } else if (track === next) {
            chain(track.player)
        }
    }

    private fun onError(track: Track) {
        if (track === current) {
            onEnded()
        } else if (track === next) {
            // Il sera rouvert à son tour, puis sauté s'il est vraiment illisible.
            if (track.isReady) chain(null)
            next = null
            release(track.player)
        }
    }

    /** Demande à Android de lancer [player] dès la fin du fichier en cours. En cas d'échec, [play] s'en charge. */
    private fun chain(player: MediaPlayer?) {
        runCatching { current?.player?.setNextMediaPlayer(player) }
            .onFailure { Log.w(TAG, "Cannot chain the next file", it) }
    }

    private fun release(player: MediaPlayer) {
        player.setOnCompletionListener(null)
        player.setOnErrorListener(null)
        player.setOnPreparedListener(null)
        releaseQuietly { player.stop() }
        player.release()
    }

    private companion object {
        const val TAG = "TrackPlayer"
    }
}
