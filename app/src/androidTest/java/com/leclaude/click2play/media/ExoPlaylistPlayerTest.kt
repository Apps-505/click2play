package com.leclaude.click2play.media

import android.os.SystemClock
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import com.leclaude.click2play.media.playback.ExoPlaylistPlayer
import com.leclaude.click2play.media.playback.TrackPosition
import com.leclaude.click2play.media.trim.WavHeader
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.math.abs

/** Lecture d'une playlist avec le vrai lecteur, sur des sons générés d'une seconde. */
@RunWith(AndroidJUnit4::class)
class ExoPlaylistPlayerTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val folder = File(instrumentation.targetContext.cacheDir, "playlist-player-test")
    private lateinit var player: ExoPlaylistPlayer
    private val finished = CountDownLatch(1)

    @Before
    fun setUp() {
        folder.mkdirs()
        onMain {
            player = ExoPlaylistPlayer(instrumentation.targetContext)
            player.onEnded = finished::countDown
        }
    }

    @After
    fun cleanUp() {
        onMain { player.release() }
        folder.deleteRecursively()
    }

    /** Écart entre la position et l'horloge : une coupure ou un saut entre deux fichiers le ferait varier. */
    private class Sample(val clockMs: Long, val playedMs: Long) {
        val offsetMs = clockMs - playedMs
    }

    @Test
    fun differentFormatsFollowEachOtherWithoutGapNorJump() {
        val files =
            listOf(sound(44_100, 1), sound(44_100, 2), sound(22_050, 1), sound(48_000, 6), sound(48_000, 8))
        onMain { player.play(files, startIndex = 0, startMs = 0) }

        val samples = mutableListOf<Sample>()
        while (finished.count > 0 && samples.size < MAX_SAMPLES) {
            onMain {
                val position = player.position
                if (player.isPlaying && position != null) samples += sample(position)
            }
            SystemClock.sleep(POLL_MS)
        }

        // Le début est ignoré : la sortie audio met un instant à se caler.
        val steady = samples.filter { it.playedMs in WARM_UP_MS..files.size * SOUND_MS - POLL_MS }
        assertWithMessage("samples").that(steady.size).isGreaterThan(MIN_SAMPLES)
        assertThat(steady.last().playedMs).isGreaterThan((files.size - 1) * SOUND_MS)
        val reference = steady.map { it.offsetMs }.sorted()[steady.size / 2]
        val worst = steady.maxBy { abs(it.offsetMs - reference) }
        assertWithMessage("drift at ${worst.playedMs} ms: ${worst.offsetMs - reference} ms")
            .that(abs(worst.offsetMs - reference))
            .isLessThan(MAX_DRIFT_MS)
        for ((before, after) in steady.zipWithNext()) assertThat(after.playedMs).isAtLeast(before.playedMs)
    }

    private fun measure(name: String, files: List<File>) {
        val end = CountDownLatch(1)
        onMain {
            player.onEnded = end::countDown
            player.play(files, startIndex = 0, startMs = 0)
        }
        val out = mutableListOf<String>()
        var origin = 0L
        while (end.count > 0 && out.size < MAX_SAMPLES) {
            onMain {
                val p = player.position
                if (player.isPlaying && p != null) {
                    val now = SystemClock.elapsedRealtime()
                    if (origin == 0L) origin = now
                    out += "${now - origin}:${p.index}:${p.positionMs}"
                }
            }
            SystemClock.sleep(POLL_MS)
        }
        results += "MESURE $name " + out.joinToString(" ")
    }

    private val results = mutableListOf<String>()

    @Test
    fun measureAll() {
        val long = File(folder, "long.wav")
        val data = ByteArray(44_100 * 2 * 5)
        long.writeBytes(WavHeader.build(44_100, 1, dataSizeBytes = data.size.toLong()) + data)
        repeat(2) {
            measure("temoin$it", listOf(long))
            measure("pareils$it", List(5) { sound(44_100, 1) })
            measure("canaux$it", List(5) { i -> sound(44_100, 1 + i % 2) })
            measure("frequences$it", List(5) { i -> sound(if (i % 2 == 0) 44_100 else 48_000, 2) })
        }
        throw AssertionError(results.joinToString("\n"))
    }

    private fun sample(position: TrackPosition) =
        Sample(SystemClock.elapsedRealtime(), position.index * SOUND_MS + position.positionMs)

    @Test
    fun anUnreadableFileIsSkipped() {
        val broken = File(folder, "broken.wav").apply { writeText("not a sound") }
        onMain { player.play(listOf(sound(44_100, 1), broken, sound(44_100, 1)), startIndex = 0, startMs = 0) }

        waitUntil("third file") { player.isPlaying && player.position?.index == 2 }
        assertThat(finished.await(TIMEOUT_MS, TimeUnit.MILLISECONDS)).isTrue()
    }

    @Test
    fun aListOfUnreadableFilesEnds() {
        val broken = File(folder, "broken.wav").apply { writeText("not a sound") }
        onMain { player.play(listOf(broken, broken), startIndex = 0, startMs = 0) }
        assertThat(finished.await(TIMEOUT_MS, TimeUnit.MILLISECONDS)).isTrue()
    }

    @Test
    fun playbackStartsAtTheGivenPositionAndCanBePaused() {
        onMain { player.play(listOf(sound(44_100, 1), sound(48_000, 2)), startIndex = 1, startMs = 400) }
        waitUntil("playing") { player.isPlaying }

        onMain {
            assertThat(player.pause()).isTrue()
            assertThat(player.isPlaying).isFalse()
            assertThat(player.position?.index).isEqualTo(1)
            assertThat(player.position?.positionMs).isAtLeast(400)
            assertThat(player.pause()).isFalse()
            player.resume()
        }
        assertThat(finished.await(TIMEOUT_MS, TimeUnit.MILLISECONDS)).isTrue()
    }

    @Test
    fun stoppingDoesNotCountAsTheEnd() {
        onMain { player.play(listOf(sound(44_100, 1)), startIndex = 0, startMs = 0) }
        waitUntil("playing") { player.isPlaying }
        onMain { player.stop() }

        assertThat(finished.await(SOUND_MS, TimeUnit.MILLISECONDS)).isFalse()
        onMain { assertThat(player.position).isNull() }
    }

    private fun onMain(action: () -> Unit) = instrumentation.runOnMainSync(action)

    private fun waitUntil(what: String, condition: () -> Boolean) {
        val end = SystemClock.elapsedRealtime() + TIMEOUT_MS
        var met = false
        while (!met && SystemClock.elapsedRealtime() < end) {
            onMain { met = condition() }
            SystemClock.sleep(POLL_MS)
        }
        assertWithMessage(what).that(met).isTrue()
    }

    /** Une seconde de silence en WAV. */
    private fun sound(sampleRate: Int, channels: Int): File {
        val data = ByteArray(sampleRate * channels * 2)
        return File(folder, "$sampleRate-$channels.wav").apply {
            writeBytes(WavHeader.build(sampleRate, channels, dataSizeBytes = data.size.toLong()) + data)
        }
    }

    private companion object {
        const val SOUND_MS = 1_000L
        const val WARM_UP_MS = 300L
        const val POLL_MS = 20L
        const val TIMEOUT_MS = 20_000L
        const val MAX_SAMPLES = 1_000
        const val MIN_SAMPLES = 30

        /** Le lecteur d'Android sautait de 500 ms à chaque fichier. */
        const val MAX_DRIFT_MS = 150L
    }
}
