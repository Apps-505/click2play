package com.leclaude.click2play.domain.library

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class CopyNameGeneratorTest {

    @Test
    fun `first copy is numbered 2`() {
        assertThat(CopyNameGenerator.nextName("Applause", listOf("Applause"))).isEqualTo("Applause (2)")
    }

    @Test
    fun `takes the first free number`() {
        val existing = listOf("Applause", "Applause (2)", "Applause (4)")
        assertThat(CopyNameGenerator.nextName("Applause", existing)).isEqualTo("Applause (3)")
    }

    @Test
    fun `trimming a copy continues the same family`() {
        val existing = listOf("Applause", "Applause (2)")
        assertThat(CopyNameGenerator.nextName("Applause (2)", existing)).isEqualTo("Applause (3)")
    }

    @Test
    fun `ignores other families with a similar prefix`() {
        val existing = listOf("Applause long (2)", "Applause")
        assertThat(CopyNameGenerator.nextName("Applause", existing)).isEqualTo("Applause (2)")
    }

    @Test
    fun `parentheses that are not a number are part of the name`() {
        assertThat(CopyNameGenerator.baseName("Intro (live)")).isEqualTo("Intro (live)")
        assertThat(CopyNameGenerator.nextName("Intro (live)", emptyList())).isEqualTo("Intro (live) (2)")
    }
}
