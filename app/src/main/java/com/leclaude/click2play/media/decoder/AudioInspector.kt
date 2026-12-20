package com.leclaude.click2play.media.decoder

import android.media.MediaMetadataRetriever
import android.util.Log
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/** Informations lues dans un fichier audio. */
data class AudioInfo(
    val durationMs: Long,
    val mimeType: String?,
)

/**
 * Vérifie qu'un fichier est un audio lisible par Android et lit sa durée.
 */
@Singleton
class AudioInspector
    @Inject
    constructor() {
        /** @return les informations du fichier, ou `null` s'il ne contient pas d'audio lisible. */
        @Suppress("TooGenericExceptionCaught")
        fun inspect(file: File): AudioInfo? {
            val retriever = MediaMetadataRetriever()
            return try {
                retriever.setDataSource(file.absolutePath)
                val hasAudio = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO)
                val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
                val mime = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE)
                if (hasAudio != null && hasAudio != "yes") return null
                if (duration == null || duration <= 0) null else AudioInfo(duration, mime)
            } catch (e: RuntimeException) {
                // Frontière : MediaMetadataRetriever lève des RuntimeException génériques sur un fichier illisible.
                Log.d(TAG, "Not a readable audio file: ${file.name}", e)
                null
            } finally {
                retriever.release()
            }
        }

        private companion object {
            const val TAG = "AudioInspector"
        }
    }
