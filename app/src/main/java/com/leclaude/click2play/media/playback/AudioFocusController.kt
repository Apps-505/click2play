package com.leclaude.click2play.media.playback

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager

/**
 * Gère le focus audio des widgets.
 *
 * Le focus est demandé en mode *transitoire* (`AUDIOFOCUS_GAIN_TRANSIENT`) : les autres
 * applications (musique, vidéo) se mettent en pause, et ne reprennent que lorsqu'on le rend.
 *
 * Singleton : le focus est **gardé pendant une pause**, alors que le service de lecture
 * s'arrête. La musique des autres applications reste donc en pause jusqu'à la fin de la
 * liste, l'appui sur Arrêter, ou jusqu'à ce qu'une autre application reprenne le focus.
 */
class AudioFocusController
constructor(context: Context) {
    /** Réactions du lecteur aux changements de focus. */
    interface Listener {
        /** Perte définitive (une autre application joue). */
        fun onFocusLost()

        /** Perte passagère (ex. appel, message vocal). */
        fun onFocusPaused()

        /** Retour du focus après une perte passagère. */
        fun onFocusResumed()
    }

    private val audioManager = context.getSystemService(AudioManager::class.java)

    /** Lecteur à prévenir ; `null` quand aucun service n'est actif (ex. pendant une pause). */
    var listener: Listener? = null

    val attributes: AudioAttributes =
        AudioAttributes
            .Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()

    private val request =
        AudioFocusRequest
            .Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(attributes)
            .setWillPauseWhenDucked(false)
            .setOnAudioFocusChangeListener { change ->
                when (change) {
                    AudioManager.AUDIOFOCUS_LOSS -> {
                        held = false
                        interrupted = false
                        listener?.onFocusLost()
                    }

                    AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                        interrupted = true
                        listener?.onFocusPaused()
                    }

                    AudioManager.AUDIOFOCUS_GAIN -> {
                        interrupted = false
                        listener?.onFocusResumed()
                    }
                }
            }.build()

    /** Vrai tant que Click2Play détient le focus (en lecture ou en pause). */
    var held = false
        private set

    /** Vrai pendant une perte passagère (ex. appel), même si elle survient pendant une pause. */
    private var interrupted = false

    /**
     * Pendant une interruption passagère, le focus est redemandé : Android le refuse pendant un appel.
     *
     * @return `true` si la lecture peut commencer.
     */
    fun request(): Boolean {
        if (held && !interrupted) return true
        val granted = audioManager.requestAudioFocus(request) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        if (granted) {
            held = true
            interrupted = false
        }
        return granted
    }

    /** Rend le focus : les applications mises en pause reprennent. */
    fun abandon() {
        if (!held) return
        audioManager.abandonAudioFocusRequest(request)
        held = false
        interrupted = false
    }
}
