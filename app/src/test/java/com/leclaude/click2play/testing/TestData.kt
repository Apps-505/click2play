package com.leclaude.click2play.testing

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.core.graphics.createBitmap
import com.leclaude.click2play.domain.model.AudioClip

/** Fabrique de données de test. */
fun clip(id: Long, name: String = "Clip $id", importedAt: Long = id, durationMs: Long = 1_000, emoji: String? = null) =
    AudioClip(
        id = id,
        displayName = name,
        fileName = "$id.mp3",
        mimeType = "audio/mpeg",
        durationMs = durationMs,
        sizeBytes = 1_024,
        importedAtEpochMs = importedAt,
        emoji = emoji,
    )

/** Image rectangulaire et opaque, comme une photo : bandes rouge, blanche et rouge. */
fun testPhoto(): Bitmap = createBitmap(256, 160).apply {
    eraseColor(Color.RED)
    Canvas(this).drawRect(0f, 60f, 256f, 100f, Paint().apply { color = Color.WHITE })
}
