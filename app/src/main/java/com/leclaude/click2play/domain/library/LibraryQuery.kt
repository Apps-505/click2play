package com.leclaude.click2play.domain.library

import com.leclaude.click2play.core.util.normalizedForSearch
import com.leclaude.click2play.domain.model.AudioClip
import java.text.Collator
import java.util.Locale

/** Critère de tri de la bibliothèque. */
enum class SortField { NAME, IMPORT_DATE }

/**
 * Recherche et tri appliqués à la liste de la bibliothèque.
 *
 * @property search texte recherché dans le nom (insensible à la casse et aux accents).
 * @property sortField critère de tri.
 * @property ascending ordre croissant (A→Z, plus ancien d'abord) si vrai.
 */
data class LibraryQuery(
    val search: String = "",
    val sortField: SortField = SortField.IMPORT_DATE,
    val ascending: Boolean = false,
) {
    /** Applique la recherche puis le tri à [clips]. */
    fun apply(clips: List<AudioClip>, locale: Locale = Locale.getDefault()): List<AudioClip> {
        val collator = Collator.getInstance(locale).apply { strength = Collator.PRIMARY }
        val needle = search.trim().normalizedForSearch()
        val filtered =
            if (needle.isEmpty()) {
                clips
            } else {
                clips.filter {
                    it.displayName.normalizedForSearch().contains(needle)
                }
            }
        val comparator: Comparator<AudioClip> =
            when (sortField) {
                SortField.NAME -> Comparator { a, b -> collator.compare(a.displayName, b.displayName) }
                SortField.IMPORT_DATE -> compareBy { it.importedAtEpochMs }
            }
        return filtered.sortedWith(if (ascending) comparator else comparator.reversed())
    }
}
