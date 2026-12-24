package com.leclaude.click2play.ui.components

import android.app.Application
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class LeaveGuardTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var left = false

    private fun clickClose(hasChanges: Boolean) {
        composeRule.setContent {
            val close = leaveGuard(hasChanges) { left = true }
            TextButton(onClick = close) { Text("Close") }
        }
        composeRule.onNodeWithText("Close").performClick()
    }

    @Test
    fun `leaves at once without changes`() {
        clickClose(hasChanges = false)
        assertThat(left).isTrue()
    }

    @Test
    fun `staying keeps the screen open`() {
        clickClose(hasChanges = true)
        composeRule.onNodeWithText("Keep editing").performClick()
        composeRule.onAllNodesWithText("Discard").assertCountEquals(0)
        assertThat(left).isFalse()
    }

    @Test
    fun `discarding leaves the screen`() {
        clickClose(hasChanges = true)
        assertThat(left).isFalse()
        composeRule.onNodeWithText("Discard").performClick()
        assertThat(left).isTrue()
    }
}
