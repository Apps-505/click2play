package com.leclaude.click2play.domain.library

/**
 * Calcule le nom d'une copie (fichier découpé) : « Nom (2) », « Nom (3) »…
 *
 * Le suffixe numérique éventuel du nom source est ignoré : découper « Nom (2) »
 * donne le premier numéro libre de la famille « Nom », par exemple « Nom (3) ».
 */
object CopyNameGenerator {
    private val SUFFIX = Regex("""^(.*?) \((\d+)\)$""")

    /**
     * @param sourceName nom du fichier découpé.
     * @param existingNames noms déjà présents dans la bibliothèque.
     * @return le premier nom « base (n) » libre, avec n ≥ 2.
     */
    fun nextName(
        sourceName: String,
        existingNames: Collection<String>,
    ): String {
        val base = baseName(sourceName)
        val taken =
            existingNames.mapNotNullTo(HashSet()) { name ->
                SUFFIX
                    .matchEntire(name)
                    ?.takeIf { it.groupValues[1] == base }
                    ?.groupValues
                    ?.get(2)
                    ?.toIntOrNull()
            }
        var n = 2
        while (n in taken) n++
        return "$base ($n)"
    }

    /** Nom sans suffixe « (n) ». */
    fun baseName(name: String): String = SUFFIX.matchEntire(name.trim())?.groupValues?.get(1) ?: name.trim()
}
