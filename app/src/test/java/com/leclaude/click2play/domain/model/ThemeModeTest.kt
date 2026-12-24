package com.leclaude.click2play.domain.model

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ThemeModeTest {
    @Test
    fun `only the system mode follows the phone`() {
        assertThat(ThemeMode.SYSTEM.isDark(systemInDark = true)).isTrue()
        assertThat(ThemeMode.SYSTEM.isDark(systemInDark = false)).isFalse()
        assertThat(ThemeMode.LIGHT.isDark(systemInDark = true)).isFalse()
        assertThat(ThemeMode.DARK.isDark(systemInDark = false)).isTrue()
    }
}
