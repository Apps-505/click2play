package com.leclaude.click2play.screenshot

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import com.leclaude.click2play.domain.model.AudioClip
import com.leclaude.click2play.feature.trim.TrimScreen
import com.leclaude.click2play.feature.trim.TrimUiState
import com.leclaude.click2play.testing.clip
import com.leclaude.click2play.ui.components.DiscardChangesDialog
import org.junit.Test
import org.robolectric.annotation.Config
import kotlin.math.abs
import kotlin.math.sin

class TrimScreenshotTest : ScreenTestBase() {
    @Test
    fun trim() = capture { TrimSample() }

    @Test
    fun trimDark() = capture(darkTheme = true) { TrimSample() }

    /** Textes plus longs qu'en anglais. */
    @Test
    @Config(qualifiers = "fr-w411dp-h891dp-xxhdpi")
    fun trimFrench() = capture { TrimSample() }

    @Test
    fun trimLongName() = capture { TrimSample(longNameClips[0]) }

    @Test
    fun discardChanges() = captureDialog { DiscardChangesDialog(onStay = {}, onDiscard = {}) }

    @Composable
    private fun TrimSample(clip: AudioClip = sampleClips[0]) {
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
}
