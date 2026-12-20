package com.leclaude.click2play.domain.model

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class WidgetNamingTest {

    @Test
    fun `uses the name when there is one`() {
        assertThat(WidgetNaming.displayName("Jingles", "Buzzer")).isEqualTo("Jingles")
    }

    @Test
    fun `falls back to the first file name when the name is blank`() {
        assertThat(WidgetNaming.displayName("  ", "Buzzer")).isEqualTo("Buzzer")
        assertThat(WidgetNaming.displayName("", null)).isEmpty()
    }
}
