package com.leclaude.click2play.screenshot

import android.app.Application
import android.content.Context
import android.graphics.Color
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.activity.ComponentActivity
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.ExperimentalGlanceApi
import androidx.glance.GlanceId
import androidx.glance.action.actionStartActivity
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.compose
import androidx.glance.appwidget.provideContent
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.leclaude.click2play.MainActivity
import com.leclaude.click2play.core.emoji.Emojis
import com.leclaude.click2play.media.playback.WidgetProgress
import com.leclaude.click2play.testing.testPhoto
import com.leclaude.click2play.widget.DiscImage
import com.leclaude.click2play.widget.WidgetContent
import com.leclaude.click2play.widget.WidgetUiState
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Captures du widget tel qu'il est envoyé au lanceur (`RemoteViews`), sur un fond d'écran
 * à moitié sombre et à moitié clair.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi", application = Application::class)
class HomeWidgetScreenshotTest {
    private class Sample(val state: WidgetUiState?, val width: Int, val height: Int)

    @Test
    fun homeWidgets() = capture(
        listOf(
            // Case plus haute que large, comme sur la plupart des lanceurs : le nom n'a pas la place.
            Sample(WidgetUiState("Jingles", PURPLE, icon = null), width = 70, height = 86),
            Sample(WidgetUiState("Photo", PURPLE, photo(PURPLE)), width = 70, height = 86),
            Sample(WidgetUiState("Jingles", PURPLE, icon = null), width = 100, height = 110),
        ),
        listOf(
            Sample(WidgetUiState("", YELLOW, icon = null), width = 110, height = 70),
            Sample(WidgetUiState("Un nom beaucoup trop long", YELLOW, photo(YELLOW)), width = 100, height = 110),
            Sample(null, width = 140, height = 110),
        ),
    )

    @Test
    fun homeWidgetsPlaying() = capture(
        listOf(
            Sample(WidgetUiState("", PURPLE, icon = null, progressStep = 0), width = 70, height = 86),
            Sample(WidgetUiState("", PURPLE, icon = null, progressStep = HALF), width = 70, height = 86),
            Sample(WidgetUiState("", PURPLE, photo(PURPLE), WidgetProgress.STEPS), width = 70, height = 86),
            Sample(WidgetUiState("", RED, icon = null, progressStep = HALF), width = 70, height = 86),
        ),
        listOf(
            Sample(WidgetUiState("", Color.WHITE, icon = null, progressStep = HALF / 2), width = 70, height = 86),
            Sample(WidgetUiState("", YELLOW, icon = null, progressStep = HALF), width = 70, height = 86),
            Sample(WidgetUiState("Photo", YELLOW, photo(YELLOW), HALF), width = 100, height = 110),
        ),
    )

    @Test
    fun homeWidgetsEmoji() = capture(
        listOf(
            Sample(emojiState("Rire", PURPLE, "rolling_on_the_floor_laughing"), width = 70, height = 86),
            Sample(emojiState("Foot", PURPLE, "soccer_ball", HALF), width = 70, height = 86),
            Sample(emojiState("Rire", PURPLE, "rolling_on_the_floor_laughing"), width = 100, height = 110),
        ),
        listOf(
            Sample(emojiState("", YELLOW, "party_popper"), width = 110, height = 70),
            Sample(emojiState("Chien", YELLOW, "dog_face", HALF), width = 100, height = 110),
            Sample(emojiState("", Color.WHITE, "bell"), width = 70, height = 86),
        ),
    )

    private fun photo(backgroundArgb: Int) = DiscImage.of(testPhoto(), backgroundArgb)

    private fun emojiState(name: String, color: Int, emojiId: String, progressStep: Int? = null) =
        WidgetUiState(name, color, icon = null, progressStep, Emojis.find(emojiId))

    private fun capture(vararg rows: List<Sample>) {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val root = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
        rows.forEachIndexed { index, samples ->
            val row = LinearLayout(activity)
            row.setBackgroundColor(if (index % 2 == 0) DARK_WALLPAPER else LIGHT_WALLPAPER)
            samples.forEach { sample -> row.addView(render(activity, sample), layoutParams(activity, sample)) }
            root.addView(row)
        }
        activity.setContentView(root, ViewGroup.LayoutParams(WRAP_CONTENT, WRAP_CONTENT))
        root.captureRoboImage()
    }

    @OptIn(ExperimentalGlanceApi::class)
    private fun render(context: Context, sample: Sample): View {
        val size = DpSize(sample.width.dp, sample.height.dp)
        val remoteViews = runBlocking { TestWidget(sample.state).compose(context, size = size) }
        return remoteViews.apply(context, FrameLayout(context))
    }

    private fun layoutParams(context: Context, sample: Sample): LinearLayout.LayoutParams {
        val density = context.resources.displayMetrics.density

        fun px(dp: Int) = (dp * density).toInt()
        return LinearLayout.LayoutParams(px(sample.width), px(sample.height)).apply {
            setMargins(px(MARGIN_DP), px(MARGIN_DP), px(MARGIN_DP), px(MARGIN_DP))
        }
    }

    private class TestWidget(private val state: WidgetUiState?) : GlanceAppWidget() {
        override val sizeMode: SizeMode = SizeMode.Exact

        override suspend fun provideGlance(context: Context, id: GlanceId) = provideContent {
            WidgetContent(state, actionStartActivity<MainActivity>())
        }
    }

    private companion object {
        const val MARGIN_DP = 8
        const val HALF = WidgetProgress.STEPS / 2
        const val PURPLE = 0xFF8E24AA.toInt()
        const val RED = 0xFFE53935.toInt()
        const val YELLOW = 0xFFFDD835.toInt()
        const val DARK_WALLPAPER = 0xFF0E2A33.toInt()
        const val LIGHT_WALLPAPER = Color.LTGRAY
    }
}
