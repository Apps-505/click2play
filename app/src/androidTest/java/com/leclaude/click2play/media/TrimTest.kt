package com.leclaude.click2play.media

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.leclaude.click2play.data.local.Click2PlayDatabase
import com.leclaude.click2play.data.local.entity.AudioClipEntity
import com.leclaude.click2play.data.repository.DefaultAudioLibraryRepository
import com.leclaude.click2play.data.storage.AppFileStorage
import com.leclaude.click2play.media.decoder.AudioInspector
import com.leclaude.click2play.media.decoder.PcmDecoder
import com.leclaude.click2play.media.decoder.PcmMath
import com.leclaude.click2play.media.trim.AudioTrimmer
import com.leclaude.click2play.media.trim.WavHeader
import com.leclaude.click2play.media.waveform.DefaultWaveformExtractor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import kotlin.math.PI
import kotlin.math.sin

/** Forme d'onde et découpage avec les vrais décodeurs d'Android, sur un son généré. */
@RunWith(AndroidJUnit4::class)
class TrimTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val database = Room.inMemoryDatabaseBuilder(context, Click2PlayDatabase::class.java).build()
    private val storage = AppFileStorage(context)
    private val decoder = PcmDecoder()
    private val repository =
        DefaultAudioLibraryRepository(
            database.audioClipDao(),
            storage,
            AudioInspector(),
            AudioTrimmer(decoder, Dispatchers.Default),
            Dispatchers.IO,
        )
    private lateinit var sound: File

    @Before
    fun createSound() {
        sound = storage.newAudioFile("wav").apply { writeBytes(quietThenLoud()) }
    }

    @After
    fun cleanUp() {
        database.close()
        storage.audioDir.deleteRecursively()
    }

    @Test
    fun waveformShowsTheWholeSound() = runBlocking<Unit> {
        val peaks = DefaultWaveformExtractor(decoder, Dispatchers.Default).extract(sound, DURATION_MS, bucketCount = 10)
        for (i in 0..4) assertThat(peaks[i]).isWithin(TOLERANCE).of(QUIET)
        for (i in 5..9) assertThat(peaks[i]).isWithin(TOLERANCE).of(LOUD)
    }

    @Test
    fun trimmedCopyHasTheChosenNameAndLength() = runBlocking<Unit> {
        val id = database.audioClipDao().insert(
            AudioClipEntity(
                displayName = "Voice",
                fileName = sound.name,
                mimeType = "audio/x-wav",
                durationMs = DURATION_MS,
                sizeBytes = sound.length(),
                importedAtEpochMs = 0,
            ),
        )
        assertThat(repository.suggestCopyName(id)).isEqualTo("Voice (2)")

        val copy = repository.createTrimmedCopy(id, startMs = 500, endMs = 1_500, name = " Hello ")

        assertThat(copy.displayName).isEqualTo("Hello")
        assertThat(copy.durationMs.toDouble()).isWithin(LENGTH_TOLERANCE_MS).of(1_000.0)
    }

    /** Deux secondes en WAV mono : une première moitié faible, une seconde forte. */
    private fun quietThenLoud(): ByteArray {
        val frames = (SAMPLE_RATE * DURATION_MS / PcmMath.MS_PER_SECOND).toInt()
        val pcm = ByteArray(frames * PcmMath.BYTES_PER_PCM16_SAMPLE)
        var offset = 0
        for (i in 0 until frames) {
            val level = if (i < frames / 2) QUIET else LOUD
            val sample = level * sin(2 * PI * FREQUENCY * i / SAMPLE_RATE).toFloat()
            offset = PcmMath.writePcm16Le(PcmMath.floatToPcm16(sample), pcm, offset)
        }
        return WavHeader.build(SAMPLE_RATE, channelCount = 1, dataSizeBytes = pcm.size.toLong()) + pcm
    }

    private companion object {
        const val SAMPLE_RATE = 44_100
        const val DURATION_MS = 2_000L
        const val FREQUENCY = 440
        const val QUIET = 0.1f
        const val LOUD = 0.8f
        const val TOLERANCE = 0.02f
        const val LENGTH_TOLERANCE_MS = 30.0
    }
}
