package com.leclaude.click2play.data.repository

import android.app.Application
import android.content.Context
import androidx.core.content.edit
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.leclaude.click2play.domain.model.ThemeMode
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class DefaultSettingsRepositoryTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun `the phone setting is followed by default`() {
        assertThat(DefaultSettingsRepository(context).themeMode.value).isEqualTo(ThemeMode.SYSTEM)
    }

    @Test
    fun `the choice applies at once and survives a restart`() {
        val repository = DefaultSettingsRepository(context)
        repository.setThemeMode(ThemeMode.DARK)
        assertThat(repository.themeMode.value).isEqualTo(ThemeMode.DARK)
        assertThat(DefaultSettingsRepository(context).themeMode.value).isEqualTo(ThemeMode.DARK)
    }

    @Test
    fun `an unknown stored value falls back to the phone setting`() {
        context.getSharedPreferences("settings", Context.MODE_PRIVATE).edit { putString("theme_mode", "BLUE") }
        assertThat(DefaultSettingsRepository(context).themeMode.value).isEqualTo(ThemeMode.SYSTEM)
    }
}
