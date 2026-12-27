package com.leclaude.click2play.screenshot

import android.app.Application
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.leclaude.click2play.ui.theme.Click2PlayTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Tests d'écran : chaque écran est rendu avec des données fixes et comparé à une image
 * de référence (`app/src/test/screenshots/`).
 *
 * - Vérifier : `./gradlew verifyRoborazziDebug`
 * - Mettre à jour les références après un changement visuel voulu : `./gradlew recordRoborazziDebug`
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi", application = Application::class)
abstract class ScreenTestBase {
    @get:Rule
    val composeRule = createComposeRule()

    protected fun capture(darkTheme: Boolean = false, content: @Composable () -> Unit) {
        composeRule.setContent {
            Click2PlayTheme(darkTheme = darkTheme) {
                Surface { content() }
            }
        }
        composeRule.onRoot().captureRoboImage()
    }

    protected fun captureDialog(darkTheme: Boolean = false, content: @Composable () -> Unit) {
        composeRule.setContent { Click2PlayTheme(darkTheme = darkTheme) { content() } }
        composeRule.onNode(isDialog()).captureRoboImage()
    }
}
