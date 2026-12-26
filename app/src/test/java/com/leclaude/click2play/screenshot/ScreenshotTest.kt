package com.leclaude.click2play.screenshot

import android.app.Application
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.leclaude.click2play.R
import com.leclaude.click2play.domain.model.AudioClip
import com.leclaude.click2play.domain.model.ThemeMode
import com.leclaude.click2play.domain.model.WidgetIcon
import com.leclaude.click2play.domain.model.WidgetSummary
import com.leclaude.click2play.domain.repository.DuplicateFile
import com.leclaude.click2play.feature.library.DeleteClipDialog
import com.leclaude.click2play.feature.library.LibraryScreen
import com.leclaude.click2play.feature.library.LibraryUiState
import com.leclaude.click2play.feature.trim.TrimScreen
import com.leclaude.click2play.feature.trim.TrimUiState
import com.leclaude.click2play.feature.widgetconfig.AudioPickerContent
import com.leclaude.click2play.feature.widgetconfig.PlaylistEntry
import com.leclaude.click2play.feature.widgetconfig.WidgetConfigScreen
import com.leclaude.click2play.feature.widgetconfig.WidgetConfigUiState
import com.leclaude.click2play.feature.widgets.WidgetsScreen
import com.leclaude.click2play.feature.widgets.WidgetsUiState
import com.leclaude.click2play.testing.clip
import com.leclaude.click2play.testing.testPhoto
import com.leclaude.click2play.ui.components.AboutButton
import com.leclaude.click2play.ui.components.AboutDialog
import com.leclaude.click2play.ui.components.DiscardChangesDialog
import com.leclaude.click2play.ui.components.DuplicatesDialog
import com.leclaude.click2play.ui.components.EmojiPickerContent
import com.leclaude.click2play.ui.components.ThemeModeButton
import com.leclaude.click2play.ui.components.ThemeModeItems
import com.leclaude.click2play.ui.components.WidgetPreview
import com.leclaude.click2play.ui.theme.Click2PlayTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs
import kotlin.math.sin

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
class ScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val clips =
        listOf(
            clip(1, "Applaudissements", importedAt = 1_734_000_000_000, durationMs = 4_200, emoji = "party_popper"),
            clip(2, "Buzzer", importedAt = 1_734_100_000_000, durationMs = 1_100, emoji = "bell"),
            clip(
                3,
                "Éclat de rire",
                importedAt = 1_734_200_000_000,
                durationMs = 2_700,
                emoji = "rolling_on_the_floor_laughing",
            ),
        )

    private fun capture(darkTheme: Boolean = false, content: @Composable () -> Unit) {
        composeRule.setContent {
            Click2PlayTheme(darkTheme = darkTheme) {
                Surface { content() }
            }
        }
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun library() = capture { LibrarySample() }

    @Test
    fun libraryDark() = capture(darkTheme = true) { LibrarySample() }

    @Composable
    private fun LibrarySample(sounds: List<AudioClip> = clips) {
        LibraryScreen(
            state = LibraryUiState(isLoading = false, clips = sounds, isLibraryEmpty = false, playingClipId = 2),
            contentPadding = PaddingValues(0.dp),
            onImportClick = {},
            onSearchChange = {},
            onSortSelected = {},
            onTogglePreview = {},
            onEmojiSelected = { _, _ -> },
            onRename = { _, _ -> },
            onTrim = {},
            onDelete = {},
        )
    }

    @Test
    fun libraryEmpty() = capture {
        LibraryScreen(
            state = LibraryUiState(isLoading = false),
            contentPadding = PaddingValues(0.dp),
            onImportClick = {},
            onSearchChange = {},
            onSortSelected = {},
            onTogglePreview = {},
            onEmojiSelected = { _, _ -> },
            onRename = { _, _ -> },
            onTrim = {},
            onDelete = {},
        )
    }

    /** Textes plus longs qu'en anglais. */
    @Test
    @Config(qualifiers = "fr-w411dp-h891dp-xxhdpi")
    fun libraryFrench() = capture { LibrarySample() }

    @Test
    fun widgets() = capture { WidgetsSample(widgets) }

    @Test
    fun widgetsDark() = capture(darkTheme = true) { WidgetsSample(widgets) }

    @Test
    @Config(qualifiers = "fr-w411dp-h891dp-xxhdpi")
    fun widgetsEmptyFrench() = capture { WidgetsSample(emptyList()) }

    private val widgets = listOf(
        widget(1, "Rires", WidgetIcon.Emoji("rolling_on_the_floor_laughing"), 0xFFFDD835, clipCount = 3),
        widget(2, "", WidgetIcon.AppIcon, 0xFF3949AB, clipCount = 1),
        widget(3, "Un nom beaucoup trop long", WidgetIcon.Emoji("soccer_ball"), 0xFF43A047, clipCount = 12),
    )

    private fun widget(id: Int, name: String, icon: WidgetIcon, color: Long, clipCount: Int) = WidgetSummary(
        appWidgetId = id,
        name = name,
        icon = icon,
        backgroundColorArgb = color.toInt(),
        clipCount = clipCount,
        firstClipName = "Buzzer",
    )

    @Composable
    private fun WidgetsSample(widgets: List<WidgetSummary>) {
        WidgetsScreen(WidgetsUiState(widgets), PaddingValues(0.dp), iconFile = { null }, onEditWidget = {})
    }

    @Test
    fun widgetPreviews() = capture {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            WidgetPreview("Jingles", 0xFF8E24AA.toInt(), icon = null, size = 96.dp)
            WidgetPreview("", 0xFFFDD835.toInt(), icon = null, size = 96.dp, emojiId = "bell")
            WidgetPreview("Photo", 0xFF1E88E5.toInt(), icon = testPhoto().asImageBitmap(), size = 96.dp)
        }
    }

    @Test
    fun trim() = capture { TrimSample() }

    @Test
    fun trimDark() = capture(darkTheme = true) { TrimSample() }

    @Composable
    private fun TrimSample(clip: AudioClip = clips[0]) {
        TrimScreen(
            state = TrimUiState(
                clip = clip,
                peaks = FloatArray(200) { i -> abs(sin(i / 9f)) * (0.3f + 0.7f * (i % 23) / 23f) },
                startMs = 600,
                endMs = 3_100,
            ),
            snackbarHostState = SnackbarHostState(),
            onBack = {},
            onHandleMove = { _, _ -> },
            onNudge = { _, _ -> },
            onTogglePlay = {},
            onSaveClick = {},
        )
    }

    private fun captureDialog(darkTheme: Boolean = false, content: @Composable () -> Unit) {
        composeRule.setContent { Click2PlayTheme(darkTheme = darkTheme) { content() } }
        composeRule.onNode(isDialog()).captureRoboImage()
    }

    /** Textes plus longs qu'en anglais. */
    @Test
    @Config(qualifiers = "fr-w411dp-h891dp-xxhdpi")
    fun trimFrench() = capture { TrimSample() }

    @Test
    fun discardChanges() = captureDialog { DiscardChangesDialog(onStay = {}, onDiscard = {}) }

    @Test
    fun deleteSound() = captureDialog { DeleteClipDialog("Applaudissements", onDismiss = {}, onDelete = {}) }

    @Test
    @Config(qualifiers = "fr-w411dp-h891dp-xxhdpi")
    fun deleteSoundFrenchDark() = captureDialog(darkTheme = true) {
        DeleteClipDialog("Applaudissements", onDismiss = {}, onDelete = {})
    }

    @Test
    fun about() = captureDialog { AboutDialog(version = "1.2.0", onDismiss = {}) }

    @Test
    fun duplicates() = captureDialog {
        DuplicatesDialog(
            duplicates = listOf(
                DuplicateFile(Uri.EMPTY, "Buzzer", "Buzzer"),
                DuplicateFile(Uri.EMPTY, "sonnerie_2024", "Applaudissements"),
            ),
            onIgnore = {},
            onImport = {},
        )
    }

    @Test
    fun widgetConfig() = capture { WidgetConfigSample() }

    @Test
    fun widgetConfigDark() = capture(darkTheme = true) { WidgetConfigSample() }

    @Composable
    private fun WidgetConfigSample(icon: WidgetIcon = WidgetIcon.AppIcon, sounds: List<AudioClip> = clips) {
        WidgetConfigScreen(
            state = WidgetConfigUiState(
                isLoading = false,
                isNew = false,
                name = "Jingles",
                icon = icon,
                playlist = listOf(
                    PlaylistEntry(1, sounds[1]),
                    PlaylistEntry(2, sounds[0]),
                    PlaylistEntry(3, sounds[1]),
                ),
            ),
            library = sounds,
            snackbarHostState = SnackbarHostState(),
            iconFile = { null },
            onClose = {},
            onSave = {},
            onNameChange = {},
            onUseAppIcon = {},
            onEmojiSelected = {},
            onPickIcon = {},
            onColorChange = {},
            onAddClips = {},
            onImportAudio = {},
            onRemoveEntry = {},
            onMoveEntry = { _, _ -> },
        )
    }

    @Test
    @Config(qualifiers = "fr-w411dp-h891dp-xxhdpi")
    fun widgetConfigFrench() = capture { WidgetConfigSample(WidgetIcon.Emoji("soccer_ball")) }

    /** Noms qui commencent pareil : ils ne se distinguent que par leur fin. */
    private val longNames = listOf(
        clips[0].copy(displayName = "Applaudissements du public à la fin du premier concert de l'année"),
        clips[1].copy(displayName = "Applaudissements du public à la fin du second concert de l'année"),
    )

    @Test
    fun libraryLongNames() = capture { LibrarySample(longNames) }

    @Test
    fun trimLongName() = capture { TrimSample(longNames[0]) }

    @Test
    fun widgetConfigLongNames() = capture { WidgetConfigSample(sounds = longNames) }

    @Test
    @Config(qualifiers = "fr-w411dp-h891dp-xxhdpi")
    fun audioPickerLongNamesFrenchDark() = capture(darkTheme = true) {
        AudioPickerContent(longNames, longNames.take(1), onSelect = {}, onImport = {}, Modifier.padding(24.dp))
    }

    @Test
    @Config(qualifiers = "fr-w411dp-h891dp-xxhdpi")
    fun emojiPickerFrench() = capture { EmojiPickerSample(selectedId = "dog_face") }

    @Test
    fun emojiPickerDark() = capture(darkTheme = true) { EmojiPickerSample(selectedId = null) }

    /** Contenu de la fenêtre seul : un champ de texte dans une fenêtre empêche la capture. */
    @Composable
    private fun EmojiPickerSample(selectedId: String?) {
        EmojiPickerContent(selectedId, onSelect = {}, modifier = Modifier.padding(24.dp))
    }

    /** Bouton clair/sombre dans la barre du haut, puis ses choix ouverts. */
    @Test
    fun themeMode() = capture { ThemeModeSample(ThemeMode.SYSTEM) }

    @Test
    fun themeModeDark() = capture(darkTheme = true) { ThemeModeSample(ThemeMode.DARK) }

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
