package com.leclaude.click2play.core.emoji

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.util.Locale
import kotlin.random.Random

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class EmojisTest {
    @Test
    fun `every emoji has a unique id and a readable image`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertThat(Emojis.all.map { it.id }).containsNoDuplicates()
        Emojis.all.forEach { emoji ->
            assertThat(context.getDrawable(emoji.drawable)).isNotNull()
        }
    }

    @Test
    fun `every category has emojis`() {
        assertThat(Emojis.all.map { it.category }.toSet()).containsExactlyElementsIn(EmojiCategory.entries)
    }

    @Test
    fun `search ignores accents and case and works in both languages`() {
        assertThat(Emojis.search(" ETOILE ", category = null).map { it.id }).contains("star")
        assertThat(Emojis.search("chien", EmojiCategory.FOOD).map { it.id }).contains("dog_face")
        assertThat(Emojis.search("dog", category = null).map { it.id }).contains("dog_face")
        assertThat(Emojis.search("zzzz", category = null)).isEmpty()
    }

    @Test
    fun `names matching the search come before keywords`() {
        val results = Emojis.search("chien", category = null)
        val firstOther = results.indexOfFirst { !it.hasName("chien") }
        assertThat(firstOther).isGreaterThan(0)
        assertThat(results.drop(firstOther).none { it.hasName("chien") }).isTrue()
    }

    @Test
    fun `without text the category is listed`() {
        val foods = Emojis.search("", EmojiCategory.FOOD)
        assertThat(foods.map { it.category }.toSet()).containsExactly(EmojiCategory.FOOD)
    }

    @Test
    fun `random avoids the used emojis while some remain`() {
        val used = mutableSetOf<String>()
        val pool = Emojis.all.count { it.category in setOf(EmojiCategory.NATURE, EmojiCategory.ACTIVITIES) }
        repeat(pool) { assertThat(used.add(Emojis.random(used, Random(it)))).isTrue() }

        assertThat(Emojis.random(used)).isIn(used)
    }

    @Test
    fun `an unknown or missing emoji falls back to the default one`() {
        assertThat(Emojis.ofSound(null).id).isEqualTo(Emojis.DEFAULT_SOUND)
        assertThat(Emojis.ofSound("unknown").id).isEqualTo(Emojis.DEFAULT_SOUND)
    }

    @Test
    fun `the name follows the language`() {
        val dog = Emojis.ofSound("dog_face")
        assertThat(dog.name(Locale.FRANCE)).isEqualTo(dog.nameFr)
        assertThat(dog.name(Locale.GERMANY)).isEqualTo(dog.nameEn)
    }
}
