package com.leclaude.click2play.domain.library

import com.google.common.truth.Truth.assertThat
import com.leclaude.click2play.testing.clip
import org.junit.Test
import java.util.Locale

class LibraryQueryTest {
    private val clips =
        listOf(
            clip(1, "Éclat de rire", importedAt = 300),
            clip(2, "applaudissements", importedAt = 100),
            clip(3, "Buzzer", importedAt = 200),
        )

    private fun names(query: LibraryQuery) = query.apply(clips, Locale.FRENCH).map { it.displayName }

    @Test
    fun `default order is newest first`() {
        assertThat(names(LibraryQuery())).containsExactly("Éclat de rire", "Buzzer", "applaudissements").inOrder()
    }

    @Test
    fun `sort by name ignores case and accents`() {
        val query = LibraryQuery(sortField = SortField.NAME, ascending = true)
        assertThat(names(query)).containsExactly("applaudissements", "Buzzer", "Éclat de rire").inOrder()
    }

    @Test
    fun `sort by name descending`() {
        val query = LibraryQuery(sortField = SortField.NAME, ascending = false)
        assertThat(names(query)).containsExactly("Éclat de rire", "Buzzer", "applaudissements").inOrder()
    }

    @Test
    fun `search ignores case and accents`() {
        assertThat(names(LibraryQuery(search = "ECLAT"))).containsExactly("Éclat de rire")
        assertThat(names(LibraryQuery(search = "  zz "))).containsExactly("Buzzer")
    }

    @Test
    fun `search with no match returns an empty list`() {
        assertThat(names(LibraryQuery(search = "xyz"))).isEmpty()
    }
}
