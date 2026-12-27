package com.leclaude.click2play.media.playback

import androidx.annotation.OptIn
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.AudioProcessor.StreamMetadata
import androidx.media3.common.audio.ChannelMixingAudioProcessor
import androidx.media3.common.audio.ChannelMixingMatrix
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.common.util.UnstableApi

// Des fichiers de formats différents sont ramenés au même format : sinon, Android ouvre une nouvelle sortie
// audio entre deux fichiers, et on entend une coupure.

private const val STEREO = 2
private const val SURROUND_CHANNELS = 6
private const val MAX_CHANNELS = 8
private const val SIDE_GAIN = 0.7071f
private const val MIN_SAMPLE_RATE = 44_100

/** Ramène tous les fichiers à deux canaux : le mono sur les deux, le 5.1 et le 7.1 mélangés. */
@OptIn(UnstableApi::class)
internal fun stereoProcessor() = ChannelMixingAudioProcessor().apply {
    for (channels in 1..MAX_CHANNELS) putChannelMixingMatrix(stereoMatrix(channels))
}

@OptIn(UnstableApi::class)
private fun stereoMatrix(channels: Int): ChannelMixingMatrix = when {
    channels == 1 -> ChannelMixingMatrix(1, STEREO, floatArrayOf(1f, 1f))

    channels <= SURROUND_CHANNELS -> ChannelMixingMatrix.createForConstantPower(channels, STEREO)

    else -> {
        // 7.1 : comme le 5.1, plus les canaux latéraux, tour à tour à gauche et à droite.
        val surround = ChannelMixingMatrix.createForConstantPower(SURROUND_CHANNELS, STEREO)
        val gains = FloatArray(channels * STEREO) { i ->
            val channel = i / STEREO
            val output = i % STEREO
            when {
                channel < SURROUND_CHANNELS -> surround.getMixingCoefficient(channel, output)
                channel % STEREO == output -> SIDE_GAIN
                else -> 0f
            }
        }
        ChannelMixingMatrix(channels, STEREO, gains)
    }
}

/** Garde pour toute la liste la fréquence du premier fichier (au moins 44,1 kHz). Sans effet si elle ne change pas. */
@OptIn(UnstableApi::class)
internal class SteadyRateAudioProcessor(private val sonic: SonicAudioProcessor = SonicAudioProcessor()) :
    AudioProcessor by sonic {
    private var sampleRate: Int? = null

    override fun configure(inputAudioFormat: AudioFormat): AudioFormat {
        val rate = sampleRate ?: maxOf(inputAudioFormat.sampleRate, MIN_SAMPLE_RATE).also { sampleRate = it }
        sonic.setOutputSampleRateHz(rate)
        return sonic.configure(inputAudioFormat)
    }

    // Méthodes par défaut de l'interface Java : Kotlin ne les délègue pas de lui-même.
    override fun getDurationAfterProcessorApplied(durationUs: Long): Long =
        sonic.getDurationAfterProcessorApplied(durationUs)

    @Deprecated("Remplacée par flush(StreamMetadata)")
    @Suppress("DEPRECATION") // Exigée par l'interface de Media3.
    override fun flush() = sonic.flush()

    override fun flush(streamMetadata: StreamMetadata) = sonic.flush(streamMetadata)
}
