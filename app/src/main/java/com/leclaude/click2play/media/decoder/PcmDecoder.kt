package com.leclaude.click2play.media.decoder

import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.inject.Inject
import javax.inject.Singleton

/** Format du PCM produit : toujours 16 bits signé, entrelacé, petit-boutiste. */
data class PcmFormat(
    val sampleRate: Int,
    val channelCount: Int,
) {
    val bytesPerFrame: Int get() = channelCount * PcmMath.BYTES_PER_PCM16_SAMPLE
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
                val inputFormat = selectAudioTrack(extractor)
                if (startUs > 0) extractor.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
                codec = createDecoder(inputFormat)
                DecodeSession(extractor, codec, startUs, endUs, sink).run(isActive)
            } catch (e: IllegalStateException) {
                throw IOException("Decoding failed for $file", e)
            } finally {
                runCatching { codec?.stop() }
                runCatching { codec?.release() }
                extractor.release()
            }
        }

        private fun createDecoder(inputFormat: MediaFormat): MediaCodec {
            val mime = inputFormat.getString(MediaFormat.KEY_MIME) ?: throw IOException("Unknown mime")
            return MediaCodec.createDecoderByType(mime).apply {
                configure(inputFormat, null, null, 0)
                start()
            }
        }

        /** Sélectionne la première piste audio et renvoie son format. */
        private fun selectAudioTrack(extractor: MediaExtractor): MediaFormat {
            val index =
                (0 until extractor.trackCount).firstOrNull { i ->
                    extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
                } ?: throw IOException("No audio track")
            extractor.selectTrack(index)
            return extractor.getTrackFormat(index)
        }

        /** État d'un décodage : alimente le décodeur et vide ses tampons de sortie. */
        private class DecodeSession(
            private val extractor: MediaExtractor,
            private val codec: MediaCodec,
            private val startUs: Long,
            private val endUs: Long,
            private val sink: PcmSink,
        ) {
            private val info = MediaCodec.BufferInfo()
            private var inputDone = false
            private var outputDone = false
            private var format: PcmFormat? = null
            private var isFloat = false
            private var scratch = ByteArray(0)

            fun run(isActive: () -> Boolean) {
                while (!outputDone && isActive()) {
                    if (!inputDone) feedInput()
                    drainOutput()
                }
            }

            /** Envoie un échantillon compressé au décodeur, ou la fin de flux. */
            private fun feedInput() {
                val inIndex = codec.dequeueInputBuffer(TIMEOUT_US)
                if (inIndex < 0) return
                val buffer = codec.getInputBuffer(inIndex) ?: return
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

            /** Récupère un tampon PCM décodé, s'il y en a un. */
            private fun drainOutput() {
                val outIndex = codec.dequeueOutputBuffer(info, TIMEOUT_US)
                when {
                    outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> updateFormat(codec.outputFormat)
                    outIndex >= 0 -> {
                        if (info.size > 0) emit(codec.getOutputBuffer(outIndex))
                        codec.releaseOutputBuffer(outIndex, false)
                        // Fin de flux, ou plage demandée entièrement produite : inutile de décoder la suite.
                        val endOfStream = info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0
                        outputDone = endOfStream || info.presentationTimeUs > endUs
                    }
                }
            }

            private fun updateFormat(out: MediaFormat): PcmFormat {
                isFloat = out.containsKey(MediaFormat.KEY_PCM_ENCODING) &&
                    out.getInteger(MediaFormat.KEY_PCM_ENCODING) == AudioFormat.ENCODING_PCM_FLOAT
                val newFormat =
                    PcmFormat(
                        sampleRate = out.getInteger(MediaFormat.KEY_SAMPLE_RATE),
                        channelCount = out.getInteger(MediaFormat.KEY_CHANNEL_COUNT),
                    )
                if (format == null) sink.onFormat(newFormat)
                format = newFormat
                return newFormat
            }

            /** Transmet au [sink] les trames du tampon comprises dans la plage demandée. */
            private fun emit(buffer: ByteBuffer?) {
                buffer ?: return
                val currentFormat = format ?: updateFormat(codec.outputFormat)
                buffer.position(info.offset)
                buffer.limit(info.offset + info.size)
                buffer.order(ByteOrder.LITTLE_ENDIAN)

                val bytesPerSample = if (isFloat) PcmMath.BYTES_PER_FLOAT_SAMPLE else PcmMath.BYTES_PER_PCM16_SAMPLE
                val frameCount = info.size / (bytesPerSample * currentFormat.channelCount)
                val keep =
                    PcmMath.framesToKeep(info.presentationTimeUs, frameCount, currentFormat.sampleRate, startUs, endUs)
                if (keep.isEmpty()) return
                val outBytes = (keep.last - keep.first + 1) * currentFormat.bytesPerFrame
                if (scratch.size < outBytes) scratch = ByteArray(outBytes)
                copyFrames(buffer, keep, currentFormat.channelCount)
                sink.onPcm(scratch, outBytes)
            }

            /** Copie les trames [keep] vers [scratch] en PCM 16 bits petit-boutiste. */
            private fun copyFrames(
                buffer: ByteBuffer,
                keep: IntRange,
                channels: Int,
            ) {
                if (isFloat) {
                    val floats = buffer.asFloatBuffer()
                    var o = 0
                    for (i in keep.first * channels until (keep.last + 1) * channels) {
                        o = PcmMath.writePcm16Le(PcmMath.floatToPcm16(floats.get(i)), scratch, o)
                    }
                } else {
                    val bytesPerFrame = channels * PcmMath.BYTES_PER_PCM16_SAMPLE
                    buffer.position(buffer.position() + keep.first * bytesPerFrame)
                    buffer.get(scratch, 0, (keep.last - keep.first + 1) * bytesPerFrame)
                }
            }
        }

        private companion object {
            const val TIMEOUT_US = 10_000L

            /** Marge lue après la fin, pour vider les tampons internes du décodeur. */
            const val READ_AHEAD_US = 200_000L
        }
    }
