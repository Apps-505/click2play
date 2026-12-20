package com.leclaude.click2play.media.trim

/**
 * Manière de produire le fichier découpé, selon le codec de la source.
 *
 * Règle : conserver le format d'origine quand Android sait le réécrire,
 * sinon convertir en M4A (AAC).
 *
 * @property extension extension du fichier produit.
 * @property mimeType type MIME du fichier produit.
 */
enum class TrimOutput(
    val extension: String,
    val mimeType: String,
) {
    /** AAC : copie des trames sans réencodage, conteneur MP4. */
    COPY_MP4("m4a", "audio/mp4"),

    /** Opus : copie des trames sans réencodage, conteneur Ogg. */
    COPY_OGG("ogg", "audio/ogg"),

    /** Vorbis : copie des trames sans réencodage, conteneur WebM. */
    COPY_WEBM("webm", "audio/webm"),

    /** PCM (WAV) : découpe exacte sans perte. */
    WAV("wav", "audio/wav"),

    /** Autres codecs (MP3, FLAC, AMR…) : décodage puis encodage AAC. */
    TRANSCODE_M4A("m4a", "audio/mp4"),
    ;

    companion object {
        /** @param codecMime type MIME de la piste audio (ex. `audio/mpeg`), pas du conteneur. */
        fun forCodec(codecMime: String?): TrimOutput =
            when (codecMime) {
                "audio/mp4a-latm" -> COPY_MP4
                "audio/opus" -> COPY_OGG
                "audio/vorbis" -> COPY_WEBM
                "audio/raw" -> WAV
                else -> TRANSCODE_M4A
            }
    }
}
