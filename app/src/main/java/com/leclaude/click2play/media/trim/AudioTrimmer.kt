package com.leclaude.click2play.media.trim

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.util.Log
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
import java.io.BufferedOutputStream
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.CoroutineContext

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
         * @return le fichier produit et la manière dont il a été produit.
         */
        suspend fun trim(
            source: File,
            startMs: Long,
            endMs: Long,
            newFile: (extension: String) -> File,
        ): Pair<File, TrimOutput> =
            withContext(dispatcher) {
                require(endMs > startMs) { "endMs must be > startMs" }
                val range = (startMs * PcmMath.US_PER_MS)..(endMs * PcmMath.US_PER_MS)
                val output = TrimOutput.forCodec(readCodecMime(source))

                val copied = muxerFormatFor(output)?.let { tryCopy(source, newFile(output.extension), it, range) }
                if (copied != null) return@withContext copied to output

                val fallback = if (output == TrimOutput.WAV) TrimOutput.WAV else TrimOutput.TRANSCODE_M4A
                val target = newFile(fallback.extension)
                var success = false
                try {
                    if (fallback == TrimOutput.WAV) {
                        decodeToWav(source, target, range)
                    } else {
                        transcodeToM4a(source, target, range)
                    }
                    success = true
                } finally {
                    if (!success) target.delete()
                }
                target to fallback
            }

        private fun muxerFormatFor(output: TrimOutput): Int? =
            when (output) {
                TrimOutput.COPY_MP4 -> MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4
                TrimOutput.COPY_OGG -> MediaMuxer.OutputFormat.MUXER_OUTPUT_OGG
                TrimOutput.COPY_WEBM -> MediaMuxer.OutputFormat.MUXER_OUTPUT_WEBM
                else -> null
            }

        /**
         * Tente la copie sans réencodage.
         *
         * @return [target] en cas de succès, `null` (fichier supprimé) si le téléphone refuse.
         */
        private suspend fun tryCopy(
            source: File,
            target: File,
            muxerFormat: Int,
            range: LongRange,
        ): File? {
            val failure =
                try {
                    copyWithoutReencoding(source, target, muxerFormat, range)
                    null
                } catch (e: IOException) {
                    e
                } catch (e: IllegalStateException) {
                    e
                } catch (e: IllegalArgumentException) {
                    e
                }
            if (failure == null) return target
            target.delete()
            currentCoroutineContext().ensureActive()
            Log.i(TAG, "Copy without re-encoding refused, converting to M4A", failure)
            return null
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
            range: LongRange,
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
                muxer = MediaMuxer(target.absolutePath, muxerFormat)
                val outTrack = muxer.addTrack(format)
                muxer.start()

                extractor.seekTo(range.first, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
                val written = copySamples(extractor, muxer, outTrack, bufferSizeOf(format), range, context)
                context.ensureActive()
                if (written == 0) throw IOException("Empty selection")
                muxer.stop()
            } finally {
                runCatching { muxer?.release() }
                extractor.release()
            }
        }

        private fun bufferSizeOf(format: MediaFormat): Int =
            if (format.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                format.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE)
            } else {
                DEFAULT_SAMPLE_BUFFER
            }

        /** @return le nombre d'échantillons écrits. */
        private fun copySamples(
            extractor: MediaExtractor,
            muxer: MediaMuxer,
            outTrack: Int,
            bufferSize: Int,
            range: LongRange,
            context: CoroutineContext,
        ): Int {
            val buffer = ByteBuffer.allocate(bufferSize)
            val info = MediaCodec.BufferInfo()
            var written = 0
            while (context.isActive) {
                val size = extractor.readSampleData(buffer, 0)
                val time = extractor.sampleTime
                if (size < 0 || time >= range.last) return written
                if (time >= range.first) {
                    val isSync = extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC != 0
                    info.set(0, size, time - range.first, if (isSync) MediaCodec.BUFFER_FLAG_KEY_FRAME else 0)
                    muxer.writeSampleData(outTrack, buffer, info)
                    written++
                }
                extractor.advance()
            }
            return written
        }

        /** Décode la plage et l'écrit en WAV (PCM 16 bits). */
        private suspend fun decodeToWav(
            source: File,
            target: File,
            range: LongRange,
        ) {
            val context = currentCoroutineContext()
            val (format, dataSize) =
                BufferedOutputStream(target.outputStream()).use { out ->
                    out.write(ByteArray(WavHeader.SIZE)) // en-tête complété à la fin
                    decodeTo(out, source, range, context)
                }
            context.ensureActive()
            RandomAccessFile(target, "rw").use { raf ->
                raf.seek(0)
                raf.write(WavHeader.build(format.sampleRate, format.channelCount, dataSize))
            }
        }

        /** Décode la plage vers un PCM temporaire, puis l'encode en AAC dans un conteneur MP4. */
        private suspend fun transcodeToM4a(
            source: File,
            target: File,
            range: LongRange,
        ) {
            val context = currentCoroutineContext()
            val pcmFile = File.createTempFile("trim", ".pcm", target.parentFile)
            try {
                val (format, dataSize) =
                    BufferedOutputStream(pcmFile.outputStream()).use { out -> decodeTo(out, source, range, context) }
                context.ensureActive()
                if (dataSize == 0L) throw IOException("Empty selection")
                AacEncoder(format) { context.isActive }.encode(pcmFile, target)
                context.ensureActive()
            } finally {
                pcmFile.delete()
            }
        }

        /**
         * Décode la plage de [source] en PCM 16 bits vers [out].
         *
         * @return le format décodé et le nombre d'octets écrits.
         */
        private fun decodeTo(
            out: OutputStream,
            source: File,
            range: LongRange,
            context: CoroutineContext,
        ): Pair<PcmFormat, Long> {
            var decoded: PcmFormat? = null
            var dataSize = 0L
            decoder.decode(
                file = source,
                startUs = range.first,
                endUs = range.last,
                sink =
                    object : PcmSink {
                        override fun onFormat(format: PcmFormat) {
                            decoded = format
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
            return (decoded ?: throw IOException("No audio decoded")) to dataSize
        }

        private companion object {
            const val TAG = "AudioTrimmer"
            const val DEFAULT_SAMPLE_BUFFER = 1 shl 20
        }
    }
