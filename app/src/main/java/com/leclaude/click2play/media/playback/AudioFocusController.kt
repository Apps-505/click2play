package com.leclaude.click2play.media.playback

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager

/**
 * Gère le focus audio pendant la lecture d'un widget.
 *
 * Le focus est demandé en mode *transitoire* (`AUDIOFOCUS_GAIN_TRANSIENT`) : les autres
 * applications (musique, vidéo) se mettent en pause, puis reprennent quand on le rend.
 */
class AudioFocusController(
    context: Context,
    private val onLoss: () -> Unit,
    private val onPause: () -> Unit,
    private val onResume: () -> Unit,
) {
    private val audioManager = context.getSystemService(AudioManager::class.java)

    val attributes: AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()

    private val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
        .setAudioAttributes(attributes)
        .setWillPauseWhenDucked(false)
        .setOnAudioFocusChangeListener { change ->
            when (change) {
                AudioManager.AUDIOFOCUS_LOSS -> onLoss()
                AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> onPause()
                AudioManager.AUDIOFOCUS_GAIN -> onResume()
            }
        }
        .build()

    private var held = false

    /** @return `true` si la lecture peut commencer. */
    fun request(): Boolean {
        if (held) return true
        held = audioManager.requestAudioFocus(request) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        return held
    }

    fun abandon() {
        if (!held) return
        audioManager.abandonAudioFocusRequest(request)
        held = false
    }
}
