package com.leclaude.click2play.media.preview

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import javax.inject.Inject

/** État de l'aperçu : clé de l'élément en cours d'écoute, ou `null`. */
typealias PreviewKey = Any

/**
 * Lecteur d'aperçu utilisé dans l'application (bibliothèque, découpage).
 *
 * Une seule écoute à la fois ; à libérer avec [release] (ex. `ViewModel.onCleared`).
 * Instance non partagée : chaque ViewModel reçoit la sienne.
 */
class PreviewPlayer
    @Inject
    constructor() {
        private var player: MediaPlayer? = null
        private val _playing = MutableStateFlow<PreviewKey?>(null)

        /** Clé de l'élément en cours d'écoute. */
        val playing: StateFlow<PreviewKey?> = _playing.asStateFlow()

        /** Position de lecture en ms (0 si rien n'est lu). */
        val positionMs: Long get() = player?.takeIf { _playing.value != null }?.currentPosition?.toLong() ?: 0L

        /**
         * Lit [file] à partir de [startMs].
         *
         * @param key identifie l'élément lu (ex. l'id du clip).
         */
        @Suppress("TooGenericExceptionCaught")
        fun play(
            key: PreviewKey,
            file: File,
            startMs: Long = 0,
        ) {
            stop()
            val mp = MediaPlayer()
            player = mp
            try {
                mp.setAudioAttributes(
                    AudioAttributes
                        .Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                )
                mp.setDataSource(file.absolutePath)
                mp.setOnPreparedListener {
                    if (startMs > 0) it.seekTo(startMs, MediaPlayer.SEEK_CLOSEST)
                    it.start()
                }
                mp.setOnCompletionListener { stop() }
                mp.setOnErrorListener { _, _, _ ->
                    stop()
                    true
                }
                mp.prepareAsync()
                _playing.value = key
            } catch (e: Exception) {
                // Frontière : MediaPlayer peut lever plusieurs types d'exceptions ; toute erreur arrête l'aperçu.
                Log.w(TAG, "Preview failed for ${file.name}", e)
                stop()
            }
        }

        fun stop() {
            player?.run {
                setOnCompletionListener(null)
                setOnErrorListener(null)
                runCatching { stop() }
                release()
            }
            player = null
            _playing.value = null
        }

        fun release() = stop()

        private companion object {
            const val TAG = "PreviewPlayer"
        }
    }
