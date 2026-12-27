package com.leclaude.click2play.screenshot

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.leclaude.click2play.R
import com.leclaude.click2play.domain.model.ThemeMode
import com.leclaude.click2play.ui.components.AboutButton
import com.leclaude.click2play.ui.components.AboutDialog
import com.leclaude.click2play.ui.components.EmojiPickerContent
import com.leclaude.click2play.ui.components.ReportProblemDialog
import com.leclaude.click2play.ui.components.ThemeModeButton
import com.leclaude.click2play.ui.components.ThemeModeItems
import org.junit.Test
import org.robolectric.annotation.Config

class ComponentsScreenshotTest : ScreenTestBase() {
    @Test
    fun about() = captureDialog { AboutDialog(version = "1.2.0", onDismiss = {}) }

    @Test
    @Config(qualifiers = "fr-w411dp-h891dp-xxhdpi")
    fun reportProblemFrench() = captureDialog { ReportProblemDialog(version = "1.2.0", onDismiss = {}) }

    @Test
    fun reportProblemDark() = captureDialog(darkTheme = true) { ReportProblemDialog("1.2.0", onDismiss = {}) }

    @Test
    @Config(qualifiers = "fr-w411dp-h891dp-xxhdpi")
    fun emojiPickerFrench() = capture { EmojiPickerSample(selectedId = "dog_face") }

    @Test
    fun emojiPickerDark() = capture(darkTheme = true) { EmojiPickerSample(selectedId = null) }

    /** Bouton clair/sombre dans la barre du haut, puis ses choix ouverts. */
    @Test
    fun themeMode() = capture { ThemeModeSample(ThemeMode.SYSTEM) }

    @Test
    fun themeModeDark() = capture(darkTheme = true) { ThemeModeSample(ThemeMode.DARK) }

    /** Contenu de la fenêtre seul : un champ de texte dans une fenêtre empêche la capture. */
    @Composable
    private fun EmojiPickerSample(selectedId: String?) {
        EmojiPickerContent(selectedId, onSelect = {}, modifier = Modifier.padding(24.dp))
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun ThemeModeSample(mode: ThemeMode) {
        Column {
            TopAppBar(
                title = { Text(stringResource(R.string.title_library)) },
                actions = {
                    ThemeModeButton(mode, onSelect = {})
                    AboutButton()
                },
                windowInsets = WindowInsets(0),
            )
            ThemeModeItems(mode, onSelect = {})
        }
    }
}
