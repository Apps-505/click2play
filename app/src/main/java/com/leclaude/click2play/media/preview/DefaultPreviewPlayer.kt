package com.leclaude.click2play.media.preview

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.util.Log
import com.leclaude.click2play.core.util.releaseQuietly
import com.leclaude.click2play.domain.audio.PreviewKey
import com.leclaude.click2play.domain.audio.PreviewPlayer
import com.leclaude.click2play.media.playback.PlaybackMemory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

/**
 * [PreviewPlayer] fondé sur le `MediaPlayer` d'Android.
 *
 * Pendant l'écoute, le widget en cours de lecture est mis en pause et le reste ; les autres applications se mettent
 * en pause et reprennent ensuite. Un appel, ou un autre son lancé pendant l'écoute, l'arrête.
 *
 * Instance non partagée : chaque ViewModel reçoit la sienne.
 */
class DefaultPreviewPlayer(context: Context, private val memory: PlaybackMemory) : PreviewPlayer {
    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val attributes =
        AudioAttributes
            .Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()

    /** Distinct de celui des widgets : un widget en pause garde le sien, et le retrouve après l'écoute. */
    private val focusRequest =
        AudioFocusRequest
            .Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(attributes)
            .setOnAudioFocusChangeListener { change ->
                if (change == AudioManager.AUDIOFOCUS_LOSS || change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) stop()
            }.build()
    private var player: MediaPlayer? = null
    private val _playing = MutableStateFlow<PreviewKey?>(null)

    override val playing: StateFlow<PreviewKey?> = _playing.asStateFlow()

    override val positionMs: Long get() = player?.takeIf { _playing.value != null }?.currentPosition?.toLong() ?: 0L

    @Suppress("TooGenericExceptionCaught") // MediaPlayer lève plusieurs types d'erreurs.
    override fun play(key: PreviewKey, file: File, startMs: Long) {
        // D'un son à l'autre, le focus est gardé : la musique des autres applications ne reprend pas entre les deux.
        releasePlayer()
        memory.activePlayback?.pause()
        if (audioManager.requestAudioFocus(focusRequest) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
            stop()
            return
        }
        val mp = MediaPlayer()
        player = mp
        try {
            mp.setAudioAttributes(attributes)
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
        releasePlayer()
        audioManager.abandonAudioFocusRequest(focusRequest)
    }

    private fun releasePlayer() {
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
