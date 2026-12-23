package com.leclaude.click2play.media.preview

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Log
import com.leclaude.click2play.core.util.releaseQuietly
import com.leclaude.click2play.domain.audio.PreviewKey
import com.leclaude.click2play.domain.audio.PreviewPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

/**
 * [PreviewPlayer] fondé sur le `MediaPlayer` d'Android.
 *
 * Instance non partagée : chaque ViewModel reçoit la sienne.
 */
class DefaultPreviewPlayer : PreviewPlayer {
    private var player: MediaPlayer? = null
    private val _playing = MutableStateFlow<PreviewKey?>(null)

    override val playing: StateFlow<PreviewKey?> = _playing.asStateFlow()

    override val positionMs: Long get() = player?.takeIf { _playing.value != null }?.currentPosition?.toLong() ?: 0L

    @Suppress("TooGenericExceptionCaught")
    override fun play(key: PreviewKey, file: File, startMs: Long) {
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

    override fun stop() {
        player?.run {
            setOnCompletionListener(null)
            setOnErrorListener(null)
            releaseQuietly { stop() }
            release()
        }
        player = null
        _playing.value = null
    }

    override fun release() = stop()

    private companion object {
        const val TAG = "PreviewPlayer"
    }
}
