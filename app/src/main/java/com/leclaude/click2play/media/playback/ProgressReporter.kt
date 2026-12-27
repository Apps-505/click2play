package com.leclaude.click2play.media.playback

import android.util.Log
import com.leclaude.click2play.domain.model.AudioClip
import com.leclaude.click2play.domain.repository.WidgetRefresher
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Tient à jour la progression affichée autour des widgets, et ne les redessine que si elle change.
 *
 * Travaille dans la portée de l'application : [PlaybackService] s'arrête dès la pause ou la fin de la liste,
 * avant le dernier dessin. À appeler depuis le thread principal.
 */
class ProgressReporter(
    private val store: WidgetProgressStore,
    private val refresher: WidgetRefresher,
    private val scope: CoroutineScope,
) {
    fun report(widgetId: Int, playlist: List<AudioClip>, position: TrackPosition, isPlaying: Boolean) =
        show(widgetId, WidgetProgress.at(playlist, position, isPlaying))

    /** Lecture en cours, après [playedMs] de [playlist]. */
    fun reportPlaying(widgetId: Int, playlist: List<AudioClip>, playedMs: Long) =
        show(widgetId, WidgetProgress.after(playlist, playedMs, isPlaying = true))

    /** Fin de la liste : le cercle reste complet [COMPLETE_HOLD_MS], puis disparaît. */
    fun complete(widgetId: Int, playlist: List<AudioClip>) {
        val complete = WidgetProgress(playlist.map { it.id }, WidgetProgress.STEPS, isPlaying = false)
        show(widgetId, complete)
        scope.launch {
            delay(COMPLETE_HOLD_MS)
            // Comparaison d'instance : une lecture relancée entre-temps garde son cercle.
            if (store[widgetId] === complete) show(widgetId, null)
        }
    }

    fun clear(widgetId: Int) = show(widgetId, null)

    @Suppress("TooGenericExceptionCaught") // Un widget non redessiné ne coupe pas la lecture.
    private fun show(widgetId: Int, progress: WidgetProgress?) {
        if (store[widgetId] == progress) return
        store[widgetId] = progress
        // Le widget observe déjà [store], mais chaque demande garde Glance à 20 images par seconde au lieu de 5.
        scope.launch {
            try {
                refresher.refresh(widgetId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Frontière : un widget qui ne se redessine pas ne doit pas couper la lecture.
                Log.w(TAG, "Cannot refresh widget $widgetId", e)
            }
        }
    }

    companion object {
        const val COMPLETE_HOLD_MS = 1_000L
        private const val TAG = "ProgressReporter"
    }
}
