package com.leclaude.click2play.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.leclaude.click2play.domain.model.ThemeMode
import com.leclaude.click2play.ui.components.ThemeModeButton
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class ThemeModeButtonTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `the menu shows the current choice and changes it`() {
        var mode by mutableStateOf(ThemeMode.SYSTEM)
        composeRule.setContent { ThemeModeButton(mode, onSelect = { mode = it }) }

        composeRule.onNodeWithContentDescription("App appearance").performClick()
        composeRule.onNodeWithText("Same as phone").assertIsSelected()
        composeRule.onNodeWithText("Dark").assertIsNotSelected().performClick()
        composeRule.onNodeWithText("Dark").assertDoesNotExist()

        assertThat(mode).isEqualTo(ThemeMode.DARK)
        composeRule.onNodeWithContentDescription("App appearance").performClick()
        composeRule.onNodeWithText("Dark").assertIsSelected()
    }
}
