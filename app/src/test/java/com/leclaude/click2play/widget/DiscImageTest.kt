package com.leclaude.click2play.widget

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.core.graphics.createBitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.leclaude.click2play.testing.testPhoto
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class)
class DiscImageTest {
    @Test
    fun `a white stripe under the circle makes it black`() {
        assertThat(DiscImage.of(testPhoto(), Color.BLUE).circleArgb).isEqualTo(Color.BLACK)
    }

    @Test
    fun `only the pixels under the circle count`() {
        val whiteCenter = image(Color.BLUE) { drawCircle(50f, 50f, 40f, Paint().apply { color = Color.WHITE }) }

        assertThat(DiscImage.of(whiteCenter, Color.WHITE).circleArgb).isEqualTo(Color.WHITE)
    }

    @Test
    fun `the background color shows through transparent parts`() {
        val transparent = image(Color.TRANSPARENT)

        val onYellow = DiscImage.of(transparent, Color.YELLOW)

        assertThat(onYellow.bitmap.getPixel(50, 50)).isEqualTo(Color.YELLOW)
        assertThat(onYellow.circleArgb).isEqualTo(Color.BLACK)
        assertThat(DiscImage.of(transparent, Color.BLUE).circleArgb).isEqualTo(Color.WHITE)
    }

    private fun image(argb: Int, draw: Canvas.() -> Unit = {}): Bitmap = createBitmap(100, 100).apply {
        eraseColor(argb)
        Canvas(this).draw()
    }
}
