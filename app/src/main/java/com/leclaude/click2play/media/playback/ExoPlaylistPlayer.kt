package com.leclaude.click2play.media.playback

import android.content.Context
import android.util.Log
import androidx.annotation.OptIn
import androidx.core.net.toUri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.FileDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.RenderersFactory
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.audio.MediaCodecAudioRenderer
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.extractor.DefaultExtractorsFactory
import java.io.File

/**
 * Lecture sans coupure avec ExoPlayer (ADR 0017) : une seule sortie audio
 * sert pour toute la liste, et la position ne saute pas d'un fichier à l'autre.
 *
 * Le focus audio et le casque débranché sont gérés par [PlaybackService].
 */
@OptIn(UnstableApi::class)
class ExoPlaylistPlayer(private val context: Context) : PlaylistPlayer {
    override var onEnded: () -> Unit = {}

    private val player = buildPlayer().apply { addListener(PlayerListener()) }

    override val position: TrackPosition?
        get() {
            if (player.mediaItemCount == 0) return null
            val durationMs = player.duration.takeIf { it != C.TIME_UNSET && it > 0 }
            return TrackPosition(player.currentMediaItemIndex, player.currentPosition.toInt(), durationMs)
        }

    override val isPlaying: Boolean get() = player.isPlaying

    override fun play(files: List<File>, startIndex: Int, startMs: Int) {
        player.setMediaItems(files.map { MediaItem.fromUri(it.toUri()) }, startIndex, startMs.toLong())
        player.prepare()
        player.play()
    }

    override fun pause(): Boolean {
        val wasPlaying = player.mediaItemCount > 0 && player.playWhenReady
        player.pause()
        return wasPlaying
    }

    override fun resume() = player.play()

    override fun stop() {
        player.stop()
        player.clearMediaItems()
    }

    override fun release() = player.release()

    private inner class PlayerListener : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            // Vider la liste donne aussi l'état « terminé ».
            if (playbackState == Player.STATE_ENDED && player.mediaItemCount > 0) onEnded()
        }

        override fun onPlayerError(error: PlaybackException) {
            Log.w(TAG, "Cannot play file ${player.currentMediaItemIndex}", error)
            if (player.hasNextMediaItem()) {
                player.seekToNextMediaItem()
                player.prepare()
            } else {
                onEnded()
            }
        }
    }

    /** Lecteur réduit au son et aux fichiers locaux. */
    private fun buildPlayer(): ExoPlayer {
        val renderers =
            RenderersFactory { handler, _, audioListener, _, _ ->
                val sink = DefaultAudioSink.Builder(context)
                    .setAudioProcessors(arrayOf(stereoProcessor(), SteadyRateAudioProcessor()))
                    .build()
                arrayOf(MediaCodecAudioRenderer(context, MediaCodecSelector.DEFAULT, handler, audioListener, sink))
            }
        // Sans cela, une reprise au milieu d'un MP3 ou d'un AAC sans index repartirait du début.
        val extractors = DefaultExtractorsFactory().setConstantBitrateSeekingEnabled(true)
        val attributes =
            AudioAttributes
                .Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .build()
        return ExoPlayer
            .Builder(context, renderers, ProgressiveMediaSource.Factory(FileDataSource.Factory(), extractors))
            .setAudioAttributes(attributes, false)
            // Le décodage se fait dans l'application : le téléphone ne doit pas s'endormir pendant la lecture.
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
    }

    private companion object {
        const val TAG = "ExoPlaylistPlayer"
    }
}
