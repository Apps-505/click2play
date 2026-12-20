package com.leclaude.click2play.media.trim

import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import com.leclaude.click2play.core.di.DefaultDispatcher
import com.leclaude.click2play.media.decoder.PcmDecoder
import com.leclaude.click2play.media.decoder.PcmFormat
import com.leclaude.click2play.media.decoder.PcmMath
import com.leclaude.click2play.media.decoder.PcmSink
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Extrait une portion d'un fichier audio vers un nouveau fichier.
 *
 * Le format de sortie est choisi par [TrimOutput.forCodec]. Si la copie sans
 * réencodage échoue (conteneur refusé par le téléphone), on se rabat sur une
 * conversion en M4A.
 */
@Singleton
class AudioTrimmer
    @Inject
    constructor(
        private val decoder: PcmDecoder,
        @DefaultDispatcher private val dispatcher: CoroutineDispatcher,
    ) {
        /**
         * @param newFile fabrique du fichier de sortie à partir de son extension.
         * @return le fichier produit et son type MIME.
         */
        suspend fun trim(
            source: File,
            startMs: Long,
            endMs: Long,
            newFile: (extension: String) -> File,
        ): Pair<File, TrimOutput> =
            withContext(dispatcher) {
                require(endMs > startMs) { "endMs must be > startMs" }
                val startUs = startMs * 1000
                val endUs = endMs * 1000
                val output = TrimOutput.forCodec(readCodecMime(source))

                val copyMuxerFormat =
                    when (output) {
                        TrimOutput.COPY_MP4 -> MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4
                        TrimOutput.COPY_OGG -> MediaMuxer.OutputFormat.MUXER_OUTPUT_OGG
                        TrimOutput.COPY_WEBM -> MediaMuxer.OutputFormat.MUXER_OUTPUT_WEBM
                        else -> null
                    }
                if (copyMuxerFormat != null) {
                    val target = newFile(output.extension)
                    try {
                        copyWithoutReencoding(source, target, copyMuxerFormat, startUs, endUs)
                        return@withContext target to output
                    } catch (e: Exception) {
                        target.delete()
                        currentCoroutineContext().ensureActive()
                        // Repli : conversion en M4A.
                    }
                }

                val fallback = if (output == TrimOutput.WAV) TrimOutput.WAV else TrimOutput.TRANSCODE_M4A
                val target = newFile(fallback.extension)
                try {
                    if (fallback == TrimOutput.WAV) {
                        decodeToWav(source, target, startUs, endUs)
                    } else {
                        transcodeToM4a(source, target, startUs, endUs)
                    }
                } catch (e: Exception) {
                    target.delete()
                    throw e
                }
                target to fallback
            }

        private fun readCodecMime(file: File): String? {
            val extractor = MediaExtractor()
            return try {
                extractor.setDataSource(file.absolutePath)
                (0 until extractor.trackCount)
                    .map { extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME) }
                    .firstOrNull { it?.startsWith("audio/") == true }
            } finally {
                extractor.release()
            }
        }

        /** Copie les trames compressées comprises dans la plage, sans réencodage. */
        private suspend fun copyWithoutReencoding(
            source: File,
            target: File,
            muxerFormat: Int,
            startUs: Long,
            endUs: Long,
        ) {
            val context = currentCoroutineContext()
            val extractor = MediaExtractor()
            var muxer: MediaMuxer? = null
            try {
                extractor.setDataSource(source.absolutePath)
                val track =
                    (0 until extractor.trackCount).first {
                        extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
                    }
                extractor.selectTrack(track)
                val format = extractor.getTrackFormat(track)
                val bufferSize =
                    if (format.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                        format.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE)
                    } else {
                        DEFAULT_SAMPLE_BUFFER
                    }
                muxer = MediaMuxer(target.absolutePath, muxerFormat)
                val outTrack = muxer.addTrack(format)
                muxer.start()

                extractor.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
                val buffer = ByteBuffer.allocate(bufferSize)
                val info = MediaCodec.BufferInfo()
                var written = 0
                while (context.isActive) {
                    val size = extractor.readSampleData(buffer, 0)
                    if (size < 0) break
                    val time = extractor.sampleTime
                    if (time >= endUs) break
                    if (time >= startUs) {
                        val flags =
                            if (extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC != 0) {
                                MediaCodec.BUFFER_FLAG_KEY_FRAME
                            } else {
                                0
                            }
                        info.set(0, size, time - startUs, flags)
                        muxer.writeSampleData(outTrack, buffer, info)
                        written++
                    }
                    extractor.advance()
                }
                context.ensureActive()
                if (written == 0) throw IOException("Empty selection")
                muxer.stop()
            } finally {
                runCatching { muxer?.release() }
                extractor.release()
            }
        }

        /** Décode la plage et l'écrit en WAV (PCM 16 bits). */
        private suspend fun decodeToWav(
            source: File,
            target: File,
            startUs: Long,
            endUs: Long,
        ) {
            val context = currentCoroutineContext()
            var format: PcmFormat? = null
            var dataSize = 0L
            BufferedOutputStream(target.outputStream()).use { out ->
                out.write(ByteArray(WavHeader.SIZE)) // en-tête complété à la fin
                decoder.decode(
                    file = source,
                    startUs = startUs,
                    endUs = endUs,
                    sink =
                        object : PcmSink {
                            override fun onFormat(f: PcmFormat) {
                                format = f
                            }

                            override fun onPcm(
                                data: ByteArray,
                                length: Int,
                            ) {
                                out.write(data, 0, length)
                                dataSize += length
                            }
                        },
                    isActive = { context.isActive },
                )
            }
            context.ensureActive()
            val f = format ?: throw IOException("No audio decoded")
            RandomAccessFile(target, "rw").use { raf ->
                raf.seek(0)
                raf.write(WavHeader.build(f.sampleRate, f.channelCount, dataSize))
            }
        }

        /** Décode la plage vers un PCM temporaire, puis l'encode en AAC dans un conteneur MP4. */
        private suspend fun transcodeToM4a(
            source: File,
            target: File,
            startUs: Long,
            endUs: Long,
        ) {
            val context = currentCoroutineContext()
            val pcmFile = File.createTempFile("trim", ".pcm", target.parentFile)
            try {
                var format: PcmFormat? = null
                BufferedOutputStream(pcmFile.outputStream()).use { out ->
                    decoder.decode(
                        file = source,
                        startUs = startUs,
                        endUs = endUs,
                        sink =
                            object : PcmSink {
                                override fun onFormat(f: PcmFormat) {
                                    format = f
                                }

                                override fun onPcm(
                                    data: ByteArray,
                                    length: Int,
                                ) = out.write(data, 0, length)
                            },
                        isActive = { context.isActive },
                    )
                }
                context.ensureActive()
                val f = format ?: throw IOException("No audio decoded")
                if (pcmFile.length() == 0L) throw IOException("Empty selection")
                encodeAac(pcmFile, f, target)
            } finally {
                pcmFile.delete()
            }
        }

        private suspend fun encodeAac(
            pcmFile: File,
            format: PcmFormat,
            target: File,
        ) {
            val context = currentCoroutineContext()
            val channels = format.channelCount.coerceIn(1, 2)
            require(channels == format.channelCount) { "Only mono or stereo sources can be converted" }
            val mediaFormat =
                MediaFormat.createAudioFormat(
                    MediaFormat.MIMETYPE_AUDIO_AAC,
                    format.sampleRate,
                    channels,
                ).apply {
                    setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                    setInteger(MediaFormat.KEY_BIT_RATE, AAC_BITRATE_PER_CHANNEL * channels)
                    setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, ENCODER_INPUT_SIZE)
                }
            val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
            val muxer = MediaMuxer(target.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var muxerStarted = false
            try {
                encoder.configure(mediaFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                encoder.start()
                val info = MediaCodec.BufferInfo()
                var track = -1
                var inputDone = false
                var outputDone = false
                var framesQueued = 0L
                val chunk = ByteArray(ENCODER_INPUT_SIZE)

                BufferedInputStream(pcmFile.inputStream()).use { input ->
                    while (!outputDone) {
                        context.ensureActive()
                        if (!inputDone) {
                            val inIndex = encoder.dequeueInputBuffer(TIMEOUT_US)
                            if (inIndex >= 0) {
                                val buffer = encoder.getInputBuffer(inIndex)!!
                                buffer.clear()
                                val maxBytes = minOf(buffer.capacity(), chunk.size) / format.bytesPerFrame * format.bytesPerFrame
                                val read = readFully(input, chunk, maxBytes)
                                val pts = PcmMath.frameToUs(framesQueued, format.sampleRate)
                                if (read <= 0) {
                                    encoder.queueInputBuffer(inIndex, 0, 0, pts, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                    inputDone = true
                                } else {
                                    buffer.put(chunk, 0, read)
                                    encoder.queueInputBuffer(inIndex, 0, read, pts, 0)
                                    framesQueued += read / format.bytesPerFrame
                                }
                            }
                        }

                        val outIndex = encoder.dequeueOutputBuffer(info, TIMEOUT_US)
                        when {
                            outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                                track = muxer.addTrack(encoder.outputFormat)
                                muxer.start()
                                muxerStarted = true
                            }

                            outIndex >= 0 -> {
                                val buffer = encoder.getOutputBuffer(outIndex)!!
                                val isConfig = info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0
                                if (!isConfig && info.size > 0 && muxerStarted) {
                                    buffer.position(info.offset)
                                    buffer.limit(info.offset + info.size)
                                    muxer.writeSampleData(track, buffer, info)
                                }
                                encoder.releaseOutputBuffer(outIndex, false)
                                if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) outputDone = true
                            }
                        }
                    }
                }
                if (muxerStarted) muxer.stop() else throw IOException("Encoder produced no output")
            } finally {
                runCatching { encoder.stop() }
                runCatching { encoder.release() }
                runCatching { muxer.release() }
            }
        }

        /** Lit jusqu'à [max] octets (moins seulement en fin de fichier). */
        private fun readFully(
            input: BufferedInputStream,
            dst: ByteArray,
            max: Int,
        ): Int {
            var total = 0
            while (total < max) {
                val n = input.read(dst, total, max - total)
                if (n < 0) break
                total += n
            }
            return total
        }

        private companion object {
            const val TIMEOUT_US = 10_000L
            const val DEFAULT_SAMPLE_BUFFER = 1 shl 20
            const val ENCODER_INPUT_SIZE = 16 * 1024
            const val AAC_BITRATE_PER_CHANNEL = 96_000
        }
    }
