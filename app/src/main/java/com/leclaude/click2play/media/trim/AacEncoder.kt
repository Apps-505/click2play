package com.leclaude.click2play.media.trim

import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import com.leclaude.click2play.media.decoder.PcmFormat
import com.leclaude.click2play.media.decoder.PcmMath
import java.io.BufferedInputStream
import java.io.File
import java.io.IOException
import java.io.InputStream

/**
 * Encode un fichier PCM 16 bits brut en AAC dans un conteneur MP4 (`.m4a`).
 *
 * @param isActive interrogé à chaque tour ; renvoyer `false` interrompt l'encodage.
 */
internal class AacEncoder(
    private val format: PcmFormat,
    private val isActive: () -> Boolean,
) {
    private val info = MediaCodec.BufferInfo()
    private val chunk = ByteArray(ENCODER_INPUT_SIZE)
    private var track = -1
    private var muxerStarted = false
    private var inputDone = false
    private var outputDone = false
    private var framesQueued = 0L

    /** @throws IOException si l'encodage échoue ou ne produit rien. */
    fun encode(
        pcmFile: File,
        target: File,
    ) {
        require(format.channelCount in 1..MAX_CHANNELS) { "Only mono or stereo sources can be converted" }
        val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
        val muxer = MediaMuxer(target.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        try {
            encoder.configure(mediaFormat(), null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            encoder.start()
            BufferedInputStream(pcmFile.inputStream()).use { input -> pump(encoder, muxer, input) }
            if (!muxerStarted) throw IOException("Encoder produced no output")
            muxer.stop()
        } finally {
            runCatching { encoder.stop() }
            runCatching { encoder.release() }
            runCatching { muxer.release() }
        }
    }

    /** Alimente l'encodeur et vide sa sortie jusqu'à la fin du flux. */
    private fun pump(
        encoder: MediaCodec,
        muxer: MediaMuxer,
        input: InputStream,
    ) {
        while (!outputDone) {
            if (!isActive()) throw IOException("Encoding cancelled")
            if (!inputDone) feedInput(encoder, input)
            drainOutput(encoder, muxer)
        }
    }

    private fun mediaFormat(): MediaFormat =
        MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, format.sampleRate, format.channelCount).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, AAC_BITRATE_PER_CHANNEL * format.channelCount)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, ENCODER_INPUT_SIZE)
        }

    /** Envoie un bloc de PCM (un nombre entier de trames) à l'encodeur, ou la fin de flux. */
    private fun feedInput(
        encoder: MediaCodec,
        input: InputStream,
    ) {
        val inIndex = encoder.dequeueInputBuffer(TIMEOUT_US)
        if (inIndex < 0) return
        val buffer = encoder.getInputBuffer(inIndex) ?: return
        buffer.clear()
        val frameBytes = format.bytesPerFrame
        val maxBytes = minOf(buffer.capacity(), chunk.size) / frameBytes * frameBytes
        val read = readFully(input, chunk, maxBytes)
        val pts = PcmMath.frameToUs(framesQueued, format.sampleRate)
        if (read <= 0) {
            encoder.queueInputBuffer(inIndex, 0, 0, pts, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
            inputDone = true
        } else {
            buffer.put(chunk, 0, read)
            encoder.queueInputBuffer(inIndex, 0, read, pts, 0)
            framesQueued += read / frameBytes
        }
    }

    /** Écrit dans le conteneur un bloc AAC produit par l'encodeur, s'il y en a un. */
    private fun drainOutput(
        encoder: MediaCodec,
        muxer: MediaMuxer,
    ) {
        val outIndex = encoder.dequeueOutputBuffer(info, TIMEOUT_US)
        when {
            outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                track = muxer.addTrack(encoder.outputFormat)
                muxer.start()
                muxerStarted = true
            }
            outIndex >= 0 -> {
                val isConfig = info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0
                val hasAudioData = !isConfig && info.size > 0
                val buffer = encoder.getOutputBuffer(outIndex)
                if (buffer != null && hasAudioData && muxerStarted) {
                    buffer.position(info.offset)
                    buffer.limit(info.offset + info.size)
                    muxer.writeSampleData(track, buffer, info)
                }
                encoder.releaseOutputBuffer(outIndex, false)
                outputDone = info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0
            }
        }
    }

    /** Lit jusqu'à [max] octets (moins seulement en fin de fichier). */
    private fun readFully(
        input: InputStream,
        dst: ByteArray,
        max: Int,
    ): Int {
        var total = 0
        var n = 0
        while (total < max && n >= 0) {
            n = input.read(dst, total, max - total)
            if (n > 0) total += n
        }
        return total
    }

    private companion object {
        const val TIMEOUT_US = 10_000L
        const val ENCODER_INPUT_SIZE = 16 * 1024
        const val AAC_BITRATE_PER_CHANNEL = 96_000
        const val MAX_CHANNELS = 2
    }
}
