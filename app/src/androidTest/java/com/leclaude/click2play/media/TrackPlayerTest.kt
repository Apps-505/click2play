package com.leclaude.click2play.media

import android.media.AudioAttributes
import android.os.SystemClock
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import com.leclaude.click2play.media.playback.TrackPlayer
import com.leclaude.click2play.media.trim.WavHeader
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** Enchaînement de fichiers avec le vrai lecteur d'Android, sur des sons générés. */
@RunWith(AndroidJUnit4::class)
class TrackPlayerTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val folder = File(instrumentation.targetContext.cacheDir, "track-player-test")
    private val attributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build()
    private lateinit var files: List<File>
    private lateinit var player: TrackPlayer

    /** Pour chaque changement de fichier : le suivant jouait-il aussitôt ? */
    private val playedAtOnce = mutableListOf<Boolean>()
    private var index = 0
    private val finished = CountDownLatch(1)

    @Before
    fun createSounds() {
        folder.mkdirs()
        files = List(FILES) { File(folder, "$it.wav").apply { writeBytes(silence()) } }
        player = TrackPlayer(attributes, ::onEnded)
    }

    @After
    fun cleanUp() {
        instrumentation.runOnMainSync { player.release() }
        folder.deleteRecursively()
    }

    private fun playCurrent() = player.play(files[index], startMs = 0, upcoming = files.getOrNull(index + 1))

    private fun onEnded() {
        index++
        if (index == files.size) {
            finished.countDown()
        } else {
            playCurrent()
            playedAtOnce += player.isPlaying
        }
    }

    @Test
    fun filesFollowEachOtherWithoutLoading() {
        instrumentation.runOnMainSync { playCurrent() }
        assertWithMessage("playlist finished").that(finished.await(TIMEOUT_S, TimeUnit.SECONDS)).isTrue()
        assertThat(playedAtOnce).containsExactly(true, true)
    }

    @Test
    fun aChainedFileCanBePausedAndResumed() {
        instrumentation.runOnMainSync { playCurrent() }
        val end = SystemClock.elapsedRealtime() + TimeUnit.SECONDS.toMillis(TIMEOUT_S)
        var paused = false
        while (!paused && SystemClock.elapsedRealtime() < end) {
            SystemClock.sleep(POLL_MS)
            instrumentation.runOnMainSync { if (index == 1) paused = player.pause() }
        }
        assertWithMessage("second file paused").that(paused).isTrue()
        instrumentation.runOnMainSync {
            assertThat(player.isPlaying).isFalse()
            player.resume()
        }
        assertWithMessage("playlist finished").that(finished.await(TIMEOUT_S, TimeUnit.SECONDS)).isTrue()
    }

    private fun silence(): ByteArray {
        val data = ByteArray(SAMPLE_RATE * 2)
        return WavHeader.build(SAMPLE_RATE, channelCount = 1, dataSizeBytes = data.size.toLong()) + data
    }

    private companion object {
        const val FILES = 3
        const val SAMPLE_RATE = 44_100
        const val TIMEOUT_S = 30L
        const val POLL_MS = 20L
    }
}
