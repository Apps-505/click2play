package com.leclaude.click2play.media.playback

import android.content.Context
import android.os.PowerManager
import android.os.SystemClock
import com.leclaude.click2play.domain.model.AudioClip
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** Suit la lecture en cours et transmet son avancement à [ProgressReporter]. */
internal class ProgressTracker(
    private val context: Context,
    private val scope: CoroutineScope,
    private val player: PlaylistPlayer,
    private val progress: ProgressReporter,
) {
    private var job: Job? = null

    /** Fait avancer le cercle du widget tant que le son avance, écran allumé seulement. */
    fun start(widgetId: Int, playlist: List<AudioClip>) {
        val power = context.getSystemService(PowerManager::class.java)
        val intervalMs = WidgetProgress.intervalMs(playlist)
        val smooth = SmoothPosition()
        stop()
        job =
            scope.launch {
                while (isActive) {
                    delay(intervalMs)
                    val position = if (player.isPlaying) player.position else null
                    if (position == null) {
                        // Chargement d'un fichier ou coupure passagère du son : le cercle attend.
                        smooth.hold()
                    } else if (power.isInteractive) {
                        val playedMs = WidgetProgress.playedMs(playlist, position)
                        progress.reportPlaying(widgetId, playlist, smooth.next(SystemClock.elapsedRealtime(), playedMs))
                    }
                }
            }
    }

    fun stop() {
        job?.cancel()
    }
}
