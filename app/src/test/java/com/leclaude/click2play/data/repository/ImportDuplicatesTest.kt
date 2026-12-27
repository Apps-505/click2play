package com.leclaude.click2play.data.repository

import android.app.Application
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.leclaude.click2play.data.local.Click2PlayDatabase
import com.leclaude.click2play.data.storage.AppFileStorage
import com.leclaude.click2play.domain.repository.DuplicateFile
import com.leclaude.click2play.media.decoder.AudioInspector
import com.leclaude.click2play.media.decoder.PcmDecoder
import com.leclaude.click2play.media.trim.AudioTrimmer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import java.io.File

/** Import réel (base et fichiers) ; seule la lecture des métadonnées par Android est simulée. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class, shadows = [ImportDuplicatesTest.PlayableAudio::class])
class ImportDuplicatesTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val database = Room.inMemoryDatabaseBuilder(context, Click2PlayDatabase::class.java).build()
    private val storage = AppFileStorage(context)
    private val repository =
        DefaultAudioLibraryRepository(
            database.audioClipDao(),
            storage,
            AudioInspector(),
            AudioTrimmer(PcmDecoder(), Dispatchers.Unconfined),
            Dispatchers.Unconfined,
        )

    @After
    fun closeDatabase() = database.close()

    private fun source(name: String, content: String): String =
        Uri.fromFile(File(context.cacheDir, name).apply { writeText(content) }).toString()

    private suspend fun libraryNames() = database.audioClipDao().getAllNames()

    @Test
    fun `the same content under another name is a duplicate`() = runBlocking<Unit> {
        repository.import(listOf(source("Buzzer.mp3", "sound 1")))
        val copy = source("Copy.mp3", "sound 1")

        val result = repository.import(listOf(copy, source("Laugh.mp3", "sound 2")))

        assertThat(result.imported).isEqualTo(1)
        assertThat(result.duplicates.map { it.uri }).containsExactly(copy)
        assertThat(libraryNames()).hasSize(2)
        assertThat(storage.audioDir.listFiles()).hasLength(2)
    }

    @Test
    fun `different sounds with the same name are not duplicates`() = runBlocking<Unit> {
        repository.import(listOf(source("Buzzer.mp3", "sound 1")))
        val result = repository.import(listOf(source("Buzzer.mp3", "sound 2")))
        assertThat(result.duplicates).isEmpty()
        assertThat(libraryNames()).hasSize(2)
    }

    @Test
    fun `a file chosen twice in one import is a duplicate`() = runBlocking<Unit> {
        val result = repository.import(listOf(source("A.mp3", "sound"), source("B.mp3", "sound")))
        assertThat(result.imported).isEqualTo(1)
        assertThat(result.duplicates).hasSize(1)
    }

    @Test
    fun `an accepted duplicate is imported`() = runBlocking<Unit> {
        val uri = source("Buzzer.mp3", "sound 1")
        repository.import(listOf(uri))
        val result = repository.import(listOf(uri), allowDuplicates = true)
        assertThat(result.imported).isEqualTo(1)
        assertThat(result.duplicates).isEqualTo(emptyList<DuplicateFile>())
        assertThat(libraryNames()).hasSize(2)
    }

    @Test
    fun `each imported sound gets its own emoji`() = runBlocking<Unit> {
        repository.import(listOf(source("A.mp3", "a"), source("B.mp3", "b"), source("C.mp3", "c")))
        assertThat(emojis().toSet()).hasSize(3)
        assertThat(emojis()).doesNotContain(null)
    }

    @Test
    fun `older sounds without emoji get one and the others keep theirs`() = runBlocking<Unit> {
        repository.import(listOf(source("A.mp3", "a")))
        val dao = database.audioClipDao()
        val recent = dao.observeAll().first().single()
        dao.insert(recent.copy(id = 0, displayName = "Old", emoji = null))

        repository.assignMissingEmojis()

        val byName = dao.observeAll().first().associateBy { it.displayName }
        assertThat(byName.getValue(recent.displayName).emoji).isEqualTo(recent.emoji)
        assertThat(byName.getValue("Old").emoji).isNotNull()
        assertThat(byName.getValue("Old").emoji).isNotEqualTo(recent.emoji)
    }

    private suspend fun emojis() = database.audioClipDao().observeAll().first().map { it.emoji }

    /** Tout fichier est un son d'une seconde. */
    @Implements(MediaMetadataRetriever::class)
    class PlayableAudio {
        @Implementation
        @Suppress("UnusedParameter") // Signature de la méthode remplacée.
        fun setDataSource(path: String) = Unit

        @Implementation
        fun extractMetadata(key: Int): String? = when (key) {
            MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO -> "yes"
            MediaMetadataRetriever.METADATA_KEY_DURATION -> "1000"
            else -> null
        }
    }
}
