package com.leclaude.click2play.testing

import com.leclaude.click2play.domain.audio.PreviewKey
import com.leclaude.click2play.domain.audio.PreviewPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.File

/** Lecteur d'aperçu sans son pour les tests de ViewModel : la position est fixée par le test. */
class FakePreviewPlayer : PreviewPlayer {
    override val playing = MutableStateFlow<PreviewKey?>(null)
    override var positionMs: Long = 0

    /** Position de départ de la dernière lecture demandée. */
    var lastStartMs: Long? = null
        private set
    var released = false
        private set

    override fun play(key: PreviewKey, file: File, startMs: Long) {
        lastStartMs = startMs
        positionMs = startMs
        playing.value = key
    }

    override fun stop() {
        playing.value = null
    }

    override fun release() {
        stop()
        released = true
    }
}
