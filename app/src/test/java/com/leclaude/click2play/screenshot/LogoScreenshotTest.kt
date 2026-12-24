package com.leclaude.click2play.screenshot

import android.app.Application
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Path
import android.graphics.drawable.Drawable
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withClip
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.leclaude.click2play.R
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Logo de l'application dans un contour rond (sur un téléphone, le lanceur choisit ce contour),
 * sa petite taille et l'icône de notification, rendus par Android.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi", application = Application::class)
class LogoScreenshotTest {
    @Test
    fun logo() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val launcher = checkNotNull(context.getDrawable(R.mipmap.ic_launcher))
        val notification = checkNotNull(context.getDrawable(R.drawable.ic_notification))
        val sheet = createBitmap(600, 320).apply { eraseColor(Color.DKGRAY) }
        Canvas(sheet).run {
            drawRound(launcher, left = 20, size = 280)
            drawRound(launcher, left = 320, size = 96)
            // 24 dp en xxhdpi : taille réelle dans la barre d'état, puis agrandie.
            drawAt(notification, left = 320, size = 72, top = 150)
            drawAt(notification, left = 430, size = 150)
        }
        sheet.captureRoboImage()
    }

    private fun Canvas.drawRound(drawable: Drawable, left: Int, size: Int, top: Int = 20) {
        val radius = size / 2f
        withClip(Path().apply { addCircle(left + radius, top + radius, radius, Path.Direction.CW) }) {
            drawAt(drawable, left, size, top)
        }
    }

    private fun Canvas.drawAt(drawable: Drawable, left: Int, size: Int, top: Int = 20) {
        drawable.setBounds(left, top, left + size, top + size)
        drawable.draw(this)
    }
}
