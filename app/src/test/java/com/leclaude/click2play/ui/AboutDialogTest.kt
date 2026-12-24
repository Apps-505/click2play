package com.leclaude.click2play.ui

import android.app.Application
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.leclaude.click2play.ui.components.AboutButton
import com.leclaude.click2play.ui.components.PRIVACY_URL
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class AboutDialogTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun open(onOpen: (String) -> Unit) {
        val handler = object : UriHandler {
            override fun openUri(uri: String) = onOpen(uri)
        }
        composeRule.setContent { CompositionLocalProvider(LocalUriHandler provides handler) { AboutButton() } }
        composeRule.onNodeWithContentDescription("About").performClick()
        composeRule.onNodeWithText("Privacy policy").performClick()
    }

    @Test
    fun `the privacy policy opens in the browser`() {
        val opened = mutableListOf<String>()
        open { opened += it }
        assertThat(opened).containsExactly(PRIVACY_URL)
    }

    @Test
    fun `a phone without a browser does not crash`() {
        open { throw IllegalArgumentException("no browser") }
        composeRule.onNodeWithText("Privacy policy").assertIsDisplayed()
    }
}
