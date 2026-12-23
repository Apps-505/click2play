package com.leclaude.click2play.core.util

import android.util.Log

private const val TAG = "ReleaseQuietly"

/**
 * Exécute une libération de ressource ([block]) sans interrompre les suivantes : une erreur est seulement journalisée.
 * Un lecteur ou un codec déjà arrêté ou en erreur refuse par exemple `stop()`.
 */
internal fun releaseQuietly(block: () -> Unit) {
    val error = runCatching(block).exceptionOrNull()
    if (error != null) Log.w(TAG, "Release failed", error)
}
