package com.leclaude.click2play.screenshot

import android.net.Uri
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.leclaude.click2play.domain.model.AudioClip
import com.leclaude.click2play.domain.repository.DuplicateFile
import com.leclaude.click2play.feature.library.DeleteClipDialog
import com.leclaude.click2play.feature.library.LibraryScreen
import com.leclaude.click2play.feature.library.LibraryUiState
import com.leclaude.click2play.ui.components.DuplicatesDialog
import org.junit.Test
import org.robolectric.annotation.Config

class LibraryScreenshotTest : ScreenTestBase() {
    @Test
    fun library() = capture { LibrarySample() }

    @Test
    fun libraryDark() = capture(darkTheme = true) { LibrarySample() }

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
    fun libraryLongNames() = capture { LibrarySample(longNameClips) }

    @Test
    fun deleteSound() = captureDialog { DeleteClipDialog("Applaudissements", onDismiss = {}, onDelete = {}) }

    @Test
    @Config(qualifiers = "fr-w411dp-h891dp-xxhdpi")
    fun deleteSoundFrenchDark() = captureDialog(darkTheme = true) {
        DeleteClipDialog("Applaudissements", onDismiss = {}, onDelete = {})
    }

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

    @Composable
    private fun LibrarySample(sounds: List<AudioClip> = sampleClips) {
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
}
