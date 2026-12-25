package com.leclaude.click2play.core.emoji

import androidx.annotation.DrawableRes
import com.leclaude.click2play.core.util.normalizedForSearch
import java.util.Locale
import kotlin.random.Random

/** Catégories proposées dans le choix d'un emoji, dans l'ordre d'affichage. */
enum class EmojiCategory { FACES, ACTIVITIES, NATURE, FOOD, TRAVEL, OBJECTS }

/**
 * Un emoji du catalogue (Fluent Emoji, style Flat).
 *
 * @property id enregistré avec les sons et les widgets : ne jamais le renommer ni le retirer.
 * @property keywords autres mots de recherche, en français et en anglais.
 */
data class Emoji(
    val id: String,
    val category: EmojiCategory,
    val nameFr: String,
    val nameEn: String,
    val keywords: String,
    @param:DrawableRes val drawable: Int,
) {
    private val searchNames by lazy { "$nameFr $nameEn".normalizedForSearch() }
    private val searchKeywords by lazy { keywords.normalizedForSearch() }

    fun name(locale: Locale): String = if (locale.language == Locale.FRENCH.language) nameFr else nameEn

    internal fun hasName(needle: String) = needle in searchNames

    internal fun hasKeyword(needle: String) = needle in searchKeywords
}

/** Accès au catalogue d'emojis. */
object Emojis {
    /** Affiché tant qu'un son n'a pas reçu le sien. */
    const val DEFAULT_SOUND = "musical_notes"

    /** Tirés au hasard : animaux, plantes, fêtes et sports, pour éviter une mauvaise surprise (cercueil, seringue…). */
    private val RANDOM_CATEGORIES = setOf(EmojiCategory.NATURE, EmojiCategory.ACTIVITIES)

    val all: List<Emoji> get() = emojiCatalog

    private val byId by lazy { all.associateBy { it.id } }

    fun find(id: String): Emoji? = byId[id]

    /** Emoji d'un son, ou celui par défaut s'il n'en a pas encore. */
    fun ofSound(id: String?): Emoji = id?.let(::find) ?: byId.getValue(DEFAULT_SOUND)

    /**
     * Recherche dans tout le catalogue, sans tenir compte des majuscules ni des accents : les noms d'abord,
     * puis les mots-clés. Sans texte, renvoie [category] (toutes si `null`).
     */
    fun search(text: String, category: EmojiCategory?): List<Emoji> {
        val needle = text.trim().normalizedForSearch()
        if (needle.isEmpty()) return all.filter { category == null || it.category == category }
        val (named, others) = all.partition { it.hasName(needle) }
        return named + others.filter { it.hasKeyword(needle) }
    }

    /** Identifiant tiré au hasard, absent de [used] tant qu'il en reste. */
    fun random(used: Set<String>, random: Random = Random.Default): String {
        val candidates = all.filter { it.category in RANDOM_CATEGORIES }
        return candidates.filter { it.id !in used }.ifEmpty { candidates }.random(random).id
    }
}
