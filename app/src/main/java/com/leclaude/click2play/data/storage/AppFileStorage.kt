package com.leclaude.click2play.data.storage

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import java.io.File
import java.io.IOException
import java.util.UUID

/** Métadonnées d'un document choisi dans l'explorateur de fichiers. */
data class SourceDocument(val displayName: String?, val mimeType: String?, val sizeBytes: Long?)

/**
 * Stockage privé de l'application (`files/audio` et `files/icons`).
 *
 * Toutes les méthodes sont bloquantes : à appeler hors du thread principal.
 */
class AppFileStorage
constructor(private val context: Context) {
    private val resolver: ContentResolver get() = context.contentResolver

    val audioDir: File get() = File(context.filesDir, AUDIO_DIR).apply { mkdirs() }
    val iconDir: File get() = File(context.filesDir, ICON_DIR).apply { mkdirs() }

    fun audioFile(fileName: String) = File(audioDir, fileName)

    fun iconFile(fileName: String) = File(iconDir, fileName)

    /** Lit le nom, le type et la taille d'un document. */
    fun describe(uri: Uri): SourceDocument {
        var name: String? = null
        var size: Long? = null
        resolver
            .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIndex >= 0 && !cursor.isNull(nameIndex)) name = cursor.getString(nameIndex)
                    if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) size = cursor.getLong(sizeIndex)
                }
            }
        return SourceDocument(name, resolver.getType(uri), size)
    }

    /**
     * Copie un document dans `files/audio` sous un nom unique.
     *
     * @param extension extension à conserver (sans point), si connue.
     */
    @Throws(IOException::class)
    fun copyAudio(uri: Uri, extension: String?): File {
        val target = newAudioFile(extension)
        var success = false
        try {
            val input = resolver.openInputStream(uri) ?: throw IOException("Cannot open $uri")
            input.use { src -> target.outputStream().use { dst -> src.copyTo(dst) } }
            success = true
        } finally {
            if (!success) target.delete()
        }
        return target
    }

    /** Fichier audio vide au nom unique, pour une écriture (ex. découpage). */
    fun newAudioFile(extension: String?): File {
        val suffix = extension?.takeIf { it.isNotBlank() }?.let { ".$it" }.orEmpty()
        return File(audioDir, UUID.randomUUID().toString() + suffix)
    }

    /**
     * Importe une image comme icône : décodée, réduite à [ICON_MAX_PX] px de côté
     * au maximum, puis enregistrée en PNG.
     */
    @Throws(IOException::class)
    fun importIcon(uri: Uri): File {
        val source = ImageDecoder.createSource(resolver, uri)
        val bitmap =
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                val w = info.size.width
                val h = info.size.height
                val scale = minOf(1f, ICON_MAX_PX.toFloat() / maxOf(w, h))
                decoder.setTargetSize((w * scale).toInt().coerceAtLeast(1), (h * scale).toInt().coerceAtLeast(1))
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        val target = File(iconDir, UUID.randomUUID().toString() + ".png")
        target.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, it) }
        bitmap.recycle()
        return target
    }

    /** Vrai si les deux fichiers ont exactement le même contenu ; faux si l'un d'eux n'existe pas. */
    fun haveSameContent(first: File, second: File): Boolean {
        if (!first.exists() || !second.exists() || first.length() != second.length()) return false
        return first.inputStream().buffered().use { a ->
            second.inputStream().buffered().use { b ->
                var byte = a.read()
                while (byte != END_OF_FILE && byte == b.read()) byte = a.read()
                byte == END_OF_FILE
            }
        }
    }

    fun deleteAudio(fileName: String) {
        audioFile(fileName).delete()
    }

    fun deleteIcon(fileName: String) {
        iconFile(fileName).delete()
    }

    /** Extension à partir du nom ou, à défaut, du type MIME. */
    fun extensionOf(document: SourceDocument): String? = document.displayName
        ?.substringAfterLast('.', "")
        ?.takeIf { it.isNotEmpty() && it.length <= MAX_EXTENSION_LENGTH }
        ?: document.mimeType?.let { MimeTypeMap.getSingleton().getExtensionFromMimeType(it) }

    companion object {
        const val AUDIO_DIR = "audio"
        const val ICON_DIR = "icons"
        const val ICON_MAX_PX = 256

        /** Qualité PNG (ignorée par le format, sans perte). */
        private const val PNG_QUALITY = 100

        private const val END_OF_FILE = -1

        /** Au-delà, le texte après le dernier point n'est pas une extension (ex. « Mon.enregistrement »). */
        private const val MAX_EXTENSION_LENGTH = 5
    }
}
