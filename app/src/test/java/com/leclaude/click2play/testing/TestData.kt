package com.leclaude.click2play.testing

import com.leclaude.click2play.domain.model.AudioClip

/** Fabrique de données de test. */
fun clip(
    id: Long,
    name: String = "Clip $id",
    importedAt: Long = id,
    durationMs: Long = 1_000,
) = AudioClip(
    id = id,
    displayName = name,
    fileName = "$id.mp3",
    mimeType = "audio/mpeg",
    durationMs = durationMs,
    sizeBytes = 1_024,
    importedAtEpochMs = importedAt,
)
