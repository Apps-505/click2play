package com.leclaude.click2play.releasetest

import android.app.Instrumentation
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertWithMessage
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Pose le widget comme le ferait un lanceur, avec l'application réduite par R8. */
@RunWith(AndroidJUnit4::class)
class WidgetReleaseTest {
    private val instrumentation: Instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private lateinit var host: AppWidgetHost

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
        instrumentation.runOnMainSync { host.stopListening() }
        host.deleteHost()
        shell("appwidget revokebind --package ${context.packageName} --user 0")
    }

    @Test
    fun widgetLeavesItsLoadingState() {
        val manager = AppWidgetManager.getInstance(context)
        val provider = ComponentName(APP_PACKAGE, "$APP_PACKAGE.widget.Click2PlayWidgetReceiver")
        val id = host.allocateAppWidgetId()
        assertWithMessage("widget bound").that(manager.bindAppWidgetIdIfAllowed(id, provider)).isTrue()

        lateinit var view: AppWidgetHostView
        instrumentation.runOnMainSync { view = host.createView(context, id, manager.getAppWidgetInfo(id)) }

        val app = context.createPackageContext(APP_PACKAGE, 0)
        val textId = app.resources.getIdentifier("widget_not_configured", "string", APP_PACKAGE)
        val expected = if (textId != 0) app.getString(textId) else FALLBACK_TEXT
        val end = SystemClock.elapsedRealtime() + TIMEOUT_MS
        var descriptions = emptyList<String>()
        while (expected !in descriptions && SystemClock.elapsedRealtime() < end) {
            SystemClock.sleep(POLL_MS)
            instrumentation.runOnMainSync { descriptions = view.descriptions() }
        }
        assertWithMessage("widget content").that(descriptions).contains(expected)
    }

    private fun View.descriptions(): List<String> {
        val children = if (this is ViewGroup) (0 until childCount).map(::getChildAt) else emptyList()
        return listOfNotNull(contentDescription?.toString()) + children.flatMap { it.descriptions() }
    }

    /** Lit la sortie jusqu'au bout : la commande est alors terminée. */
    private fun shell(command: String): String {
        val output = instrumentation.uiAutomation.executeShellCommand(command)
        return ParcelFileDescriptor.AutoCloseInputStream(output).bufferedReader().use { it.readText() }
    }

    private companion object {
        const val APP_PACKAGE = "com.leclaude.click2play"
        const val HOST_ID = 505

        /** Texte anglais de l'application, si R8 a raccourci le nom de la ressource. */
        const val FALLBACK_TEXT = "Tap to set up"
        const val TIMEOUT_MS = 60_000L
        const val POLL_MS = 500L
    }
}
