package com.leclaude.click2play.testing

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.leclaude.click2play.media.playback.PlaylistPlayer
import com.leclaude.click2play.media.playback.TrackPosition
import java.io.File

/** Lecteur sans son, qui avance avec l'horloge simulée de Robolectric. Chaque fichier dure [trackMs]. */
class FakePlaylistPlayer(private val trackMs: Long) : PlaylistPlayer {
    private val handler = Handler(Looper.getMainLooper())
    private var count = 0
    private var elapsedMs = 0L
    private var startedAt: Long? = null

    override var onEnded: () -> Unit = {}

    private val nowMs get() = elapsedMs + (startedAt?.let { SystemClock.uptimeMillis() - it } ?: 0)

    override val position: TrackPosition?
        get() {
            if (count == 0) return null
            val index = (nowMs / trackMs).toInt().coerceAtMost(count - 1)
            return TrackPosition(index, (nowMs - index * trackMs).toInt(), trackMs)
        }

    override val isPlaying: Boolean get() = startedAt != null

    override fun play(files: List<File>, startIndex: Int, startMs: Int) {
        stop()
        count = files.size
        elapsedMs = startIndex * trackMs + startMs
        resume()
    }

    override fun pause(): Boolean {
        val wasPlaying = isPlaying
        elapsedMs = nowMs
        startedAt = null
        handler.removeCallbacksAndMessages(null)
        return wasPlaying
    }

    override fun resume() {
        startedAt = SystemClock.uptimeMillis()
        handler.postDelayed({ onEnded() }, count * trackMs - elapsedMs)
    }

    override fun stop() {
        pause()
        count = 0
    }

    override fun release() = stop()
}
