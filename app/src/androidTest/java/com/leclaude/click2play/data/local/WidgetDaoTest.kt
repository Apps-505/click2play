package com.leclaude.click2play.data.local

import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.leclaude.click2play.data.local.dao.AudioClipDao
import com.leclaude.click2play.data.local.dao.WidgetDao
import com.leclaude.click2play.data.local.entity.AudioClipEntity
import com.leclaude.click2play.data.local.entity.WidgetEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Vérifie le schéma Room : ordre, doublons, CASCADE et RESTRICT. */
@RunWith(AndroidJUnit4::class)
class WidgetDaoTest {
    private lateinit var db: Click2PlayDatabase
    private lateinit var clipDao: AudioClipDao
    private lateinit var widgetDao: WidgetDao

    @Before
    fun setUp() {
        db =
            Room
                .inMemoryDatabaseBuilder(
                    ApplicationProvider.getApplicationContext(),
                    Click2PlayDatabase::class.java,
                ).build()
        clipDao = db.audioClipDao()
        widgetDao = db.widgetDao()
    }

    @After
    fun tearDown() = db.close()

    private suspend fun insertClip(name: String): Long = clipDao.insert(
        AudioClipEntity(
            displayName = name,
            fileName = "$name.mp3",
            mimeType = "audio/mpeg",
            durationMs = 1_000,
            sizeBytes = 10,
            importedAtEpochMs = 0,
        ),
    )

    private fun widget(id: Int, name: String = "W$id") =
        WidgetEntity(appWidgetId = id, name = name, iconFileName = null, backgroundColorArgb = 0, shape = "CIRCLE")

    @Test
    fun playlistKeepsOrderAndDuplicates() = runTest {
        val a = insertClip("a")
        val b = insertClip("b")
        widgetDao.replace(widget(7), listOf(b, a, b))

        assertThat(widgetDao.getPlaylist(7).map { it.displayName }).containsExactly("b", "a", "b").inOrder()
        assertThat(
            widgetDao
                .observeAllWithCount()
                .first()
                .single()
                .clipCount,
        ).isEqualTo(3)
    }

    @Test
    fun replaceOverwritesThePreviousPlaylist() = runTest {
        val a = insertClip("a")
        val b = insertClip("b")
        widgetDao.replace(widget(7), listOf(a, b))
        widgetDao.replace(widget(7, "Renamed"), listOf(b))

        assertThat(widgetDao.getPlaylist(7).map { it.displayName }).containsExactly("b")
        assertThat(widgetDao.get(7)?.name).isEqualTo("Renamed")
    }

    @Test
    fun deletingAWidgetDeletesItsItems() = runTest {
        val a = insertClip("a")
        widgetDao.replace(widget(7), listOf(a))
        widgetDao.delete(listOf(7))

        assertThat(widgetDao.getPlaylist(7)).isEmpty()
        assertThat(clipDao.getWidgetNamesUsing(a)).isEmpty()
    }

    @Test
    fun clipUsedByAWidgetCannotBeDeleted() = runTest {
        val a = insertClip("a")
        widgetDao.replace(widget(7, "Jingles"), listOf(a))

        assertThat(clipDao.getWidgetNamesUsing(a)).containsExactly("Jingles")
        val entity = clipDao.getById(a)!!
        assertThrows(SQLiteConstraintException::class.java) {
            kotlinx.coroutines.runBlocking { clipDao.delete(entity) }
        }
    }

    @Test
    fun soundsWithoutEmojiAreFoundThenUpdated() = runTest {
        val a = insertClip("a")
        val b = insertClip("b")
        clipDao.setEmoji(a, "bell")

        assertThat(clipDao.getIdsWithoutEmoji()).containsExactly(b)
        assertThat(clipDao.getUsedEmojis()).containsExactly("bell")
    }

    @Test
    fun widgetEmojiIsKept() = runTest {
        val a = insertClip("a")
        widgetDao.replace(widget(7).copy(iconEmoji = "dog_face"), listOf(a))

        assertThat(widgetDao.get(7)?.iconEmoji).isEqualTo("dog_face")
        assertThat(widgetDao.observeAllWithCount().first().single().iconEmoji).isEqualTo("dog_face")
    }

    @Test
    fun orphanWidgetsAreFound() = runTest {
        val a = insertClip("a")
        widgetDao.replace(widget(1), listOf(a))
        widgetDao.replace(widget(2), listOf(a))

        assertThat(widgetDao.getAllExcept(listOf(1)).map { it.appWidgetId }).containsExactly(2)
    }

    @Test
    fun unnamedWidgetIsDesignatedByItsFirstFile() = runTest {
        val a = insertClip("a")
        val b = insertClip("b")
        widgetDao.replace(widget(7, name = ""), listOf(b, a))

        assertThat(clipDao.getWidgetNamesUsing(a)).containsExactly("b")
        val summary = widgetDao.observeAllWithCount().first().single()
        assertThat(summary.firstClipName).isEqualTo("b")
    }
}
