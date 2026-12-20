package com.leclaude.click2play.media.decoder

import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import java.io.File
import java.io.IOException
import java.nio.ByteOrder
import javax.inject.Inject
import javax.inject.Singleton

/** Format du PCM produit : toujours 16 bits signé, entrelacé, petit-boutiste. */
data class PcmFormat(val sampleRate: Int, val channelCount: Int) {
    val bytesPerFrame: Int get() = channelCount * 2
}

/** Reçoit le PCM décodé, morceau par morceau. */
interface PcmSink {
    /** Appelé une fois, avant le premier [onPcm]. */
    fun onFormat(format: PcmFormat)

    /**
     * @param data PCM 16 bits entrelacé ; seuls les [length] premiers octets sont valides.
     *  Le tableau est réutilisé : le copier s'il doit être conservé.
     */
    fun onPcm(
        data: ByteArray,
        length: Int,
    )
}

/**
 * Décode la piste audio d'un fichier en PCM 16 bits, via `MediaExtractor` et `MediaCodec`.
 *
 * Fonctionne pour tous les formats lus par Android (MP3, AAC, Vorbis, Opus, FLAC, WAV…).
 */
@Singleton
class PcmDecoder
    @Inject
    constructor() {
        /**
         * Décode la plage [startUs, endUs[ de [file] vers [sink].
         *
         * @param isActive interrogé régulièrement ; renvoyer `false` interrompt le décodage.
         * @throws IOException si le fichier ne contient pas de piste audio décodable.
         */
        @Throws(IOException::class)
        fun decode(
            file: File,
            startUs: Long = 0,
            endUs: Long = Long.MAX_VALUE,
            sink: PcmSink,
            isActive: () -> Boolean = { true },
        ) {
            val extractor = MediaExtractor()
            var codec: MediaCodec? = null
            try {
                extractor.setDataSource(file.absolutePath)
                val trackIndex = findAudioTrack(extractor) ?: throw IOException("No audio track in $file")
                extractor.selectTrack(trackIndex)
                val inputFormat = extractor.getTrackFormat(trackIndex)
                val mime = inputFormat.getString(MediaFormat.KEY_MIME) ?: throw IOException("Unknown mime")
                if (startUs > 0) extractor.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)

                codec =
                    MediaCodec.createDecoderByType(mime).apply {
                        configure(inputFormat, null, null, 0)
                        start()
                    }
                runLoop(extractor, codec, startUs, endUs, sink, isActive)
            } catch (e: IllegalStateException) {
                throw IOException("Decoding failed for $file", e)
            } finally {
                runCatching { codec?.stop() }
                runCatching { codec?.release() }
                extractor.release()
            }
        }

        private fun runLoop(
            extractor: MediaExtractor,
            codec: MediaCodec,
            startUs: Long,
            endUs: Long,
            sink: PcmSink,
            isActive: () -> Boolean,
        ) {
            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            var format: PcmFormat? = null
            var isFloat = false
            var scratch = ByteArray(0)

            while (!outputDone) {
                if (!isActive()) return

                if (!inputDone) {
                    val inIndex = codec.dequeueInputBuffer(TIMEOUT_US)
                    if (inIndex >= 0) {
                        val buffer = codec.getInputBuffer(inIndex)!!
                        val size = extractor.readSampleData(buffer, 0)
                        val sampleTime = extractor.sampleTime
                        if (size < 0 || sampleTime > endUs + READ_AHEAD_US) {
                            codec.queueInputBuffer(inIndex, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            codec.queueInputBuffer(inIndex, 0, size, sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }

                val outIndex = codec.dequeueOutputBuffer(info, TIMEOUT_US)
                when {
                    outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val out = codec.outputFormat
                        isFloat = out.containsKey(MediaFormat.KEY_PCM_ENCODING) &&
                            out.getInteger(MediaFormat.KEY_PCM_ENCODING) == AudioFormat.ENCODING_PCM_FLOAT
                        val newFormat =
                            PcmFormat(
                                sampleRate = out.getInteger(MediaFormat.KEY_SAMPLE_RATE),
                                channelCount = out.getInteger(MediaFormat.KEY_CHANNEL_COUNT),
                            )
                        if (format == null) sink.onFormat(newFormat)
                        format = newFormat
                    }

                    outIndex >= 0 -> {
                        val currentFormat =
                            format ?: codec.outputFormat.let { out ->
                                PcmFormat(
                                    out.getInteger(MediaFormat.KEY_SAMPLE_RATE),
                                    out.getInteger(MediaFormat.KEY_CHANNEL_COUNT),
                                ).also {
                                    sink.onFormat(it)
                                    format = it
                                }
                            }
                        if (info.size > 0) {
                            val buffer = codec.getOutputBuffer(outIndex)!!
                            buffer.position(info.offset)
                            buffer.limit(info.offset + info.size)
                            buffer.order(ByteOrder.LITTLE_ENDIAN)

                            val bytesPerSample = if (isFloat) 4 else 2
                            val frameCount = info.size / (bytesPerSample * currentFormat.channelCount)
                            val keep =
                                PcmMath.framesToKeep(
                                    info.presentationTimeUs,
                                    frameCount,
                                    currentFormat.sampleRate,
                                    startUs,
                                    endUs,
                                )
                            if (!keep.isEmpty()) {
                                val outBytes = (keep.last - keep.first + 1) * currentFormat.bytesPerFrame
                                if (scratch.size < outBytes) scratch = ByteArray(outBytes)
                                copyFrames(buffer, keep, currentFormat.channelCount, isFloat, scratch)
                                sink.onPcm(scratch, outBytes)
                            }
                        }
                        codec.releaseOutputBuffer(outIndex, false)
                        // Fin de flux, ou plage demandée entièrement produite : inutile de décoder la suite.
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0 ||
                            info.presentationTimeUs > endUs
                        ) {
                            outputDone = true
                        }
                    }
                }
            }
        }

        /** Copie les trames [keep] vers [out] en PCM 16 bits petit-boutiste. */
        private fun copyFrames(
            buffer: java.nio.ByteBuffer,
            keep: IntRange,
            channels: Int,
            isFloat: Boolean,
            out: ByteArray,
        ) {
            val start = buffer.position()
            var o = 0
            if (isFloat) {
                val floats = buffer.asFloatBuffer()
                for (i in keep.first * channels until (keep.last + 1) * channels) {
                    val s = PcmMath.floatToPcm16(floats.get(i)).toInt()
                    out[o++] = (s and 0xFF).toByte()
                    out[o++] = ((s shr 8) and 0xFF).toByte()
                }
            } else {
                val from = start + keep.first * channels * 2
                val length = (keep.last - keep.first + 1) * channels * 2
                buffer.position(from)
                buffer.get(out, 0, length)
            }
        }

        private fun findAudioTrack(extractor: MediaExtractor): Int? =
            (0 until extractor.trackCount).firstOrNull { index ->
                extractor.getTrackFormat(index).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
            }

        private companion object {
            const val TIMEOUT_US = 10_000L

            /** Marge lue après la fin, pour vider les tampons internes du décodeur. */
            const val READ_AHEAD_US = 200_000L
        }
    }
