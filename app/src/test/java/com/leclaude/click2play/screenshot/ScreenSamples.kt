package com.leclaude.click2play.screenshot

import com.leclaude.click2play.testing.clip

/** Sons des tests d'écran. */
internal val sampleClips =
    listOf(
        clip(1, "Applaudissements", importedAt = 1_734_000_000_000, durationMs = 4_200, emoji = "party_popper"),
        clip(2, "Buzzer", importedAt = 1_734_100_000_000, durationMs = 1_100, emoji = "bell"),
        clip(
            3,
            "Éclat de rire",
            importedAt = 1_734_200_000_000,
            durationMs = 2_700,
            emoji = "rolling_on_the_floor_laughing",
        ),
    )

/** Noms qui commencent pareil : ils ne se distinguent que par leur fin. */
internal val longNameClips = listOf(
    sampleClips[0].copy(displayName = "Applaudissements du public à la fin du premier concert de l'année"),
    sampleClips[1].copy(displayName = "Applaudissements du public à la fin du second concert de l'année"),
)
