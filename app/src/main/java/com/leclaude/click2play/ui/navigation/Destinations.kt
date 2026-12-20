package com.leclaude.click2play.ui.navigation

import com.leclaude.click2play.feature.trim.TrimViewModel

/** Destinations de navigation de l'application. */
object Destinations {
    const val LIBRARY = "library"
    const val WIDGETS = "widgets"
    const val TRIM = "trim/{${TrimViewModel.ARG_CLIP_ID}}"

    fun trim(clipId: Long) = "trim/$clipId"
}
