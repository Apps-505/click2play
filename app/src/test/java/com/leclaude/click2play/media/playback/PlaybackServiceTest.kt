package com.leclaude.click2play.media.playback

import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.leclaude.click2play.R
import com.leclaude.click2play.domain.model.AudioClip
import com.leclaude.click2play.domain.model.WidgetIcon
import com.leclaude.click2play.domain.model.WidgetSettings
import com.leclaude.click2play.domain.repository.AudioLibraryRepository
import com.leclaude.click2play.domain.repository.WidgetRefresher
import com.leclaude.click2play.domain.repository.WidgetRepository
import com.leclaude.click2play.media.preview.DefaultPreviewPlayer
import com.leclaude.click2play.testing.FakeAudioLibraryRepository
import com.leclaude.click2play.testing.FakeWidgetRepository
import com.leclaude.click2play.testing.clip
import kotlinx.coroutines.MainScope
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ServiceController
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowMediaPlayer
import org.robolectric.shadows.util.DataSource
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

/** Lecture d'un widget de bout en bout, avec le lecteur et le focus audio simulés par Robolectric. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class PlaybackServiceTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val notifications = context.getSystemService(NotificationManager::class.java)
    private val library = FakeAudioLibraryRepository()
    private val memory = PlaybackMemory()
    private val store = WidgetProgressStore()
    private val focus = AudioFocusController(context)
    private val progress = ProgressReporter(store, NoRefresh, MainScope())
    private val stopper = RemovedWidgetStopper(context, memory, progress, focus)
    private var service: ServiceController<PlaybackService>? = null

    private object NoRefresh : WidgetRefresher {
        override suspend fun refresh(appWidgetId: Int) = Unit

        override fun activeWidgetIds(): List<Int> = emptyList()
    }

    @Before
    fun setUp() {
        val clip = clip(1, durationMs = DURATION_MS)
        val slowClip = clip(2, durationMs = DURATION_MS)
        val unreadable = clip(3, durationMs = DURATION_MS)
        addMedia(clip, preparationMs = 0)
        addMedia(slowClip, preparationMs = SLOW_PREPARATION_MS)
        ShadowMediaPlayer.addException(source(unreadable), IOException("test"))
        val playlists = mapOf(
            WIDGET to listOf(clip),
            OTHER_WIDGET to listOf(clip),
            CHAINED_WIDGET to listOf(clip, slowClip),
            UNREADABLE_WIDGET to listOf(clip, unreadable, slowClip),
        )
        val widgets = playlists.map { (id, playlist) ->
            WidgetSettings(id, "Widget $id", WidgetIcon.AppIcon, 0, playlist)
        }
        startKoin {
            modules(
                module {
                    single<WidgetRepository> { FakeWidgetRepository(*widgets.toTypedArray()) }
                    single<AudioLibraryRepository> { library }
                    single { memory }
                    single { focus }
                    single { progress }
                    single { stopper }
                },
            )
        }
    }

    private fun source(clip: AudioClip) = DataSource.toDataSource(File(clip.fileName).absolutePath)

    private fun addMedia(clip: AudioClip, preparationMs: Long) {
        val info = ShadowMediaPlayer.MediaInfo(DURATION_MS.toInt(), preparationMs.toInt())
        ShadowMediaPlayer.addMediaInfo(source(clip), info)
    }

    @After
    fun tearDown() {
        service?.destroy()
        stopKoin()
    }

    /** Appui sur un widget ; comme sur un téléphone, le service arrêté par une pause est recréé. */
    private fun tap(widgetId: Int = WIDGET) {
        val running = service?.takeUnless { shadowOf(it.get()).isStoppedBySelf }
        if (running == null) service?.destroy()
        val intent = PlaybackService.tapIntent(context, widgetId)
        val controller = running ?: Robolectric.buildService(PlaybackService::class.java, intent).create()
        service = controller
        controller.get().onStartCommand(intent, 0, 1)
        waitMs(0)
    }

    private fun waitMs(ms: Long) = shadowOf(Looper.getMainLooper()).idleFor(ms, TimeUnit.MILLISECONDS)

    private fun notificationText() = notifications.activeNotifications
        .singleOrNull()
        ?.notification
        ?.extras
        ?.getString(Notification.EXTRA_TEXT)

    private fun changeFocus(change: Int) =
        shadowOf(audioManager).lastAudioFocusRequest.listener.onAudioFocusChange(change)

    /** Lit une seconde, met en pause, puis attend assez pour que l'appui suivant ne soit pas un double appui. */
    private fun playThenPause() {
        tap()
        waitMs(1_000)
        tap()
        waitMs(1_000)
        assertThat(memory.get(WIDGET)?.positionMs).isAtLeast(1_000)
    }

    @Test
    fun `the next file is ready before the current one ends`() {
        tap(CHAINED_WIDGET)
        waitMs(DURATION_MS + SLOW_PREPARATION_MS / 2)

        // Sans préparation à l'avance, le cercle attendrait encore à la moitié.
        assertThat(store[CHAINED_WIDGET]?.step).isGreaterThan(WidgetProgress.STEPS / 2)
        assertThat(store[CHAINED_WIDGET]?.isPlaying).isTrue()

        waitMs(DURATION_MS)
        assertThat(shadowOf(service!!.get()).isStoppedBySelf).isTrue()
    }

    @Test
    fun `an unreadable file in the middle is skipped`() {
        tap(UNREADABLE_WIDGET)
        waitMs(DURATION_MS + SLOW_PREPARATION_MS * 2)

        assertThat(store[UNREADABLE_WIDGET]?.step).isGreaterThan(WidgetProgress.STEPS * 2 / 3)
        assertThat(store[UNREADABLE_WIDGET]?.isPlaying).isTrue()
    }

    @Test
    fun `pausing after a change of file keeps the position in the new file`() {
        tap(CHAINED_WIDGET)
        waitMs(DURATION_MS + SLOW_PREPARATION_MS / 2)
        tap(CHAINED_WIDGET)

        assertThat(memory.get(CHAINED_WIDGET)?.index).isEqualTo(1)
        assertThat(memory.get(CHAINED_WIDGET)?.positionMs).isGreaterThan(0)
    }

    @Test
    fun `unplugging the headphones pauses and keeps the position`() {
        tap()
        waitMs(1_000)

        context.sendBroadcast(Intent(AudioManager.ACTION_AUDIO_BECOMING_NOISY))
        waitMs(0)

        assertThat(memory.get(WIDGET)?.positionMs).isAtLeast(1_000)
        assertThat(memory.pausedWidgetId).isEqualTo(WIDGET)
        assertThat(notificationText()).isEqualTo(context.getString(R.string.notification_paused))
    }

    @Test
    fun `a tap during a call keeps the paused position`() {
        playThenPause()
        val position = memory.get(WIDGET)
        changeFocus(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT)
        shadowOf(audioManager).setNextFocusRequestResponse(AudioManager.AUDIOFOCUS_REQUEST_FAILED)

        tap()

        assertThat(memory.get(WIDGET)).isEqualTo(position)
        assertThat(store[WIDGET]?.isPlaying).isFalse()
        assertThat(notificationText()).isEqualTo(context.getString(R.string.notification_paused))
    }

    @Test
    fun `a first tap during a call does nothing`() {
        shadowOf(audioManager).setNextFocusRequestResponse(AudioManager.AUDIOFOCUS_REQUEST_FAILED)

        tap()

        assertThat(memory.get(WIDGET)).isNull()
        assertThat(notifications.activeNotifications).isEmpty()
        assertThat(store[WIDGET]).isNull()
    }

    @Test
    fun `after a call, a tap resumes the paused widget`() {
        playThenPause()
        changeFocus(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT)
        changeFocus(AudioManager.AUDIOFOCUS_GAIN)

        tap()

        assertThat(store[WIDGET]?.isPlaying).isTrue()
        assertThat(store[WIDGET]?.step).isGreaterThan(0)
    }

    @Test
    fun `removing the playing widget stops the sound`() {
        tap()
        waitMs(1_000)

        stopper.onRemoved(listOf(WIDGET))

        assertThat(shadowOf(service!!.get()).isStoppedBySelf).isTrue()
        assertThat(focus.held).isFalse()
        assertThat(notifications.activeNotifications).isEmpty()
        assertThat(store[WIDGET]).isNull()
    }

    @Test
    fun `removing a paused widget removes its notification and gives the focus back`() {
        playThenPause()
        assertThat(focus.held).isTrue()

        stopper.onRemoved(listOf(WIDGET))

        assertThat(focus.held).isFalse()
        assertThat(notifications.activeNotifications).isEmpty()
        assertThat(memory.get(WIDGET)).isNull()
    }

    @Test
    fun `removing another widget changes nothing`() {
        playThenPause()
        tap(OTHER_WIDGET)

        stopper.onRemoved(listOf(WIDGET))

        assertThat(store[OTHER_WIDGET]?.isPlaying).isTrue()
        assertThat(focus.held).isTrue()
        assertThat(notificationText()).isEqualTo(context.getString(R.string.notification_playing))
    }

    @Test
    fun `listening to a sound in the app pauses the widget for good`() {
        tap()
        waitMs(1_000)
        val preview = DefaultPreviewPlayer(context, memory)

        preview.play("key", library.fileOf(clip(1)))
        assertThat(memory.pausedWidgetId).isEqualTo(WIDGET)
        assertThat(memory.get(WIDGET)?.positionMs).isAtLeast(1_000)
        assertThat(preview.playing.value).isEqualTo("key")

        preview.stop()
        waitMs(1_000)
        assertThat(store[WIDGET]?.isPlaying).isFalse()
        assertThat(notificationText()).isEqualTo(context.getString(R.string.notification_paused))
    }

    @Test
    fun `another sound stops the preview`() {
        val preview = DefaultPreviewPlayer(context, memory)
        preview.play("key", library.fileOf(clip(1)))

        changeFocus(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT)

        assertThat(preview.playing.value).isNull()
        assertThat(shadowOf(audioManager).lastAbandonedAudioFocusRequest).isNotNull()
    }

    @Test
    fun `the preview does not start during a call`() {
        shadowOf(audioManager).setNextFocusRequestResponse(AudioManager.AUDIOFOCUS_REQUEST_FAILED)
        val preview = DefaultPreviewPlayer(context, memory)

        preview.play("key", library.fileOf(clip(1)))

        assertThat(preview.playing.value).isNull()
    }

    private companion object {
        const val WIDGET = 7
        const val OTHER_WIDGET = 8
        const val CHAINED_WIDGET = 9
        const val UNREADABLE_WIDGET = 10
        const val SLOW_PREPARATION_MS = 5_000L
        const val DURATION_MS = 60_000L
    }
}
