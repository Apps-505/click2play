package com.leclaude.click2play.media.playback

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import androidx.core.content.ContextCompat

/** Prévient quand le casque est débranché ou déconnecté : le son passerait sur le haut-parleur. */
internal class NoisyAudioReceiver(private val onNoisy: () -> Unit) : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = onNoisy()

    fun register(context: Context) {
        ContextCompat.registerReceiver(
            context,
            this,
            IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
    }
}
