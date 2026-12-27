package com.leclaude.click2play.screenshot

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import com.leclaude.click2play.domain.model.AudioClip
import com.leclaude.click2play.domain.model.WidgetIcon
import com.leclaude.click2play.domain.model.WidgetSummary
import com.leclaude.click2play.feature.widgetconfig.AudioPickerContent
import com.leclaude.click2play.feature.widgetconfig.PlaylistEntry
import com.leclaude.click2play.feature.widgetconfig.WidgetConfigScreen
import com.leclaude.click2play.feature.widgetconfig.WidgetConfigUiState
import com.leclaude.click2play.feature.widgets.WidgetsScreen
import com.leclaude.click2play.feature.widgets.WidgetsUiState
import com.leclaude.click2play.testing.testPhoto
import com.leclaude.click2play.ui.components.WidgetPreview
import org.junit.Test
import org.robolectric.annotation.Config

class WidgetScreenshotTest : ScreenTestBase() {
    @Test
    fun widgets() = capture { WidgetsSample(widgets) }

    @Test
    fun widgetsDark() = capture(darkTheme = true) { WidgetsSample(widgets) }

    @Test
    @Config(qualifiers = "fr-w411dp-h891dp-xxhdpi")
    fun widgetsEmptyFrench() = capture { WidgetsSample(emptyList()) }

    @Test
    fun widgetPreviews() = capture {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            WidgetPreview("Jingles", 0xFF8E24AA.toInt(), icon = null, size = 96.dp)
            WidgetPreview("", 0xFFFDD835.toInt(), icon = null, size = 96.dp, emojiId = "bell")
            WidgetPreview("Photo", 0xFF1E88E5.toInt(), icon = testPhoto().asImageBitmap(), size = 96.dp)
        }
    }

    @Test
    fun widgetConfig() = capture { WidgetConfigSample() }

    @Test
    fun widgetConfigDark() = capture(darkTheme = true) { WidgetConfigSample() }

    @Test
    @Config(qualifiers = "fr-w411dp-h891dp-xxhdpi")
    fun widgetConfigFrench() = capture { WidgetConfigSample(WidgetIcon.Emoji("soccer_ball")) }

    @Test
    fun widgetConfigLongNames() = capture { WidgetConfigSample(sounds = longNameClips) }

    @Test
    @Config(qualifiers = "fr-w411dp-h891dp-xxhdpi")
    fun audioPickerLongNamesFrenchDark() = capture(darkTheme = true) {
        AudioPickerContent(longNameClips, longNameClips.take(1), onSelect = {}, onImport = {}, Modifier.padding(24.dp))
    }

    @Composable
    private fun WidgetsSample(widgets: List<WidgetSummary>) {
        WidgetsScreen(WidgetsUiState(widgets), PaddingValues(0.dp), iconFile = { null }, onEditWidget = {})
    }

    @Composable
    private fun WidgetConfigSample(icon: WidgetIcon = WidgetIcon.AppIcon, sounds: List<AudioClip> = sampleClips) {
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
}
