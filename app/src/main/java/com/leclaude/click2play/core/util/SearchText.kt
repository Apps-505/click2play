package com.leclaude.click2play.core.util

import java.text.Normalizer
import java.util.Locale

private val DIACRITICS = Regex("\\p{Mn}+")

/** Texte sans majuscules ni accents, pour comparer une recherche. */
internal fun String.normalizedForSearch(): String =
    Normalizer.normalize(lowercase(Locale.ROOT), Normalizer.Form.NFD).replace(DIACRITICS, "")
