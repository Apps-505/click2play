package com.leclaude.click2play.widget

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.graphics.Color
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.widget.ProgressBar
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertWithMessage
import com.leclaude.click2play.R
import com.leclaude.click2play.data.local.dao.AudioClipDao
import com.leclaude.click2play.data.local.entity.AudioClipEntity
import com.leclaude.click2play.domain.model.AudioClip
import com.leclaude.click2play.domain.model.WidgetIcon
import com.leclaude.click2play.domain.model.WidgetSettings
import com.leclaude.click2play.domain.repository.AudioLibraryRepository
import com.leclaude.click2play.domain.repository.WidgetRepository
import com.leclaude.click2play.media.playback.ProgressReporter
import com.leclaude.click2play.media.playback.TrackPosition
import com.leclaude.click2play.media.playback.WidgetProgress
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext

/** Mesure, sur un widget posé comme le ferait un lanceur, combien de fois par seconde le cercle avance. */
@RunWith(AndroidJUnit4::class)
class ProgressCircleTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val koin = GlobalContext.get()
    private val widgets: WidgetRepository = koin.get()
    private val clips: AudioClipDao = koin.get()
    private val reporter: ProgressReporter = koin.get()
    private lateinit var host: AppWidgetHost
    private var widgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    @Before
    fun setUp() {
        shell("appwidget grantbind --package ${context.packageName} --user 0")
        instrumentation.runOnMainSync {
            host = AppWidgetHost(context, HOST_ID)
            host.startListening()
        }
    }

    @After
    fun tearDown() {
        instrumentation.runOnMainSync {
            reporter.clear(widgetId)
            host.stopListening()
        }
        host.deleteHost()
        runBlocking { widgets.delete(listOf(widgetId)) }
        shell("appwidget revokebind --package ${context.packageName} --user 0")
    }

    @Test
    fun theCircleMovesSeveralTimesPerSecond() {
        val playlist = listOf(insertClip())
        val view = placeWidget(playlist)

        // DIAGNOSTIC TEMPORAIRE
        val t0 = SystemClock.elapsedRealtime()
        val log = StringBuilder()
        var last: Int? = -1
        fun watch(ms: Long) {
            val end = SystemClock.elapsedRealtime() + ms
            while (SystemClock.elapsedRealtime() < end) {
                val step = circleStep(view)
                if (step != last) log.append("\n${SystemClock.elapsedRealtime() - t0} ms : $step")
                last = step
                SystemClock.sleep(SAMPLE_MS)
            }
        }
        val receiver = object : android.content.BroadcastReceiver() {
            override fun onReceive(c: android.content.Context, intent: android.content.Intent) {
                log.append("\n${SystemClock.elapsedRealtime() - t0} ms : ${intent.action}")
            }
        }
        val filter = android.content.IntentFilter(android.content.Intent.ACTION_PACKAGE_CHANGED).apply { addDataScheme("package") }
        context.registerReceiver(receiver, filter)
        report(playlist, positionMs = 0)
        watch(25_000)
        log.append("\n--- composant modifie a ${SystemClock.elapsedRealtime() - t0} ms")
        val component = ComponentName(context, "androidx.work.impl.background.systemalarm.RescheduleReceiver")
        log.append(" (etat ${context.packageManager.getComponentEnabledSetting(component)})")
        context.packageManager.setComponentEnabledSetting(
            component,
            android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            android.content.pm.PackageManager.DONT_KILL_APP,
        )
        watch(20_000)
        context.unregisterReceiver(receiver)
        throw AssertionError("CHRONOLOGIE$log")
    }

    private fun insertClip(): AudioClip = runBlocking {
        val id = clips.insert(
            AudioClipEntity(
                displayName = "Voice",
                fileName = "progress-circle-test.wav",
                mimeType = "audio/x-wav",
                durationMs = DURATION_MS,
                sizeBytes = 1,
                importedAtEpochMs = 0,
            ),
        )
        koin.get<AudioLibraryRepository>().observeClips().first().first { it.id == id }
    }

    private fun placeWidget(playlist: List<AudioClip>): AppWidgetHostView {
        val manager = AppWidgetManager.getInstance(context)
        widgetId = host.allocateAppWidgetId()
        runBlocking { widgets.save(WidgetSettings(widgetId, "", WidgetIcon.AppIcon, Color.BLUE, playlist)) }
        val provider = ComponentName(context, Click2PlayWidgetReceiver::class.java)
        assertWithMessage("widget bound").that(manager.bindAppWidgetIdIfAllowed(widgetId, provider)).isTrue()
        lateinit var view: AppWidgetHostView
        instrumentation.runOnMainSync {
            view = host.createView(context, widgetId, manager.getAppWidgetInfo(widgetId))
        }
        return view
    }

    private fun report(playlist: List<AudioClip>, positionMs: Int) = instrumentation.runOnMainSync {
        reporter.report(widgetId, playlist, TrackPosition(index = 0, positionMs), isPlaying = true)
    }

    private fun circleStep(view: AppWidgetHostView): Int? {
        var step: Int? = null
        instrumentation.runOnMainSync { step = view.findViewById<ProgressBar>(R.id.widget_progress)?.progress }
        return step
    }

    /** Lit la sortie jusqu'au bout : la commande est alors terminée. */
    private fun shell(command: String): String {
        val output = instrumentation.uiAutomation.executeShellCommand(command)
        return ParcelFileDescriptor.AutoCloseInputStream(output).bufferedReader().use { it.readText() }
    }

    private companion object {
        const val HOST_ID = 506
        const val DURATION_MS = 12_600L
        const val MEASURE_MS = 4_000L
        const val SAMPLE_MS = 10L
        const val TIMEOUT_MS = 60_000L
        const val TIMEOUT_POLL_MS = 100L

        /** 6 par seconde, trois fois plus qu'avec un relevé toutes les 500 ms ; un téléphone fait mieux. */
        const val MIN_POSITIONS = 24
    }
}
