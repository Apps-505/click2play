package com.leclaude.click2play.widget

import androidx.compose.ui.unit.dp
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class WidgetLayoutTest {
    @Test
    fun `the name needs enough height`() {
        assertThat(WidgetLayout.showsLabel("Jingles", 99.dp)).isFalse()
        assertThat(WidgetLayout.showsLabel("Jingles", 100.dp)).isTrue()
    }

    @Test
    fun `a blank name takes no room`() {
        assertThat(WidgetLayout.showsLabel(" ", 200.dp)).isFalse()
    }
}
