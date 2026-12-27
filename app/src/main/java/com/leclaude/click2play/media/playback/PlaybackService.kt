package com.leclaude.click2play.media.playback

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.ServiceCompat
import com.leclaude.click2play.domain.model.AudioClip
import com.leclaude.click2play.domain.repository.AudioLibraryRepository
import com.leclaude.click2play.domain.repository.WidgetRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject

/**
 * Service de premier plan qui lit la playlist d'un widget.
 *
 * Intentions reçues :
 * - [PlaybackIntents.ACTION_TAP] : appui sur un widget, interprété par [TapPolicy] (pause, reprise, relance) ;
 * - [PlaybackIntents.ACTION_RESUME] : bouton Reprendre de la notification ;
 * - [PlaybackIntents.ACTION_STOP] : bouton Arrêter de la notification (la position est oubliée).
 *
 * En pause, la position est gardée dans [PlaybackMemory], la notification reste
 * (avec Reprendre et Arrêter) et le service s'arrête.
 *
 * La progression affichée autour des widgets est transmise à [ProgressReporter].
 */
class PlaybackService : Service() {
    private data class Playing(val widgetId: Int, val playlist: List<AudioClip>)

    private val widgetRepository: WidgetRepository by inject()

    private val libraryRepository: AudioLibraryRepository by inject()

    private val memory: PlaybackMemory by inject()

    private val focus: AudioFocusController by inject()

    private val progress: ProgressReporter by inject()

    private val player: PlaylistPlayer by inject()

    private val scope: CoroutineScope = MainScope()

    private val notification = PlaybackNotification(this)

    private val progressTracker by lazy { ProgressTracker(this, scope, player, progress) }

    /** Playlist confiée au lecteur (`null` à l'arrêt et pendant le chargement). */
    private var playing: Playing? = null
    private var loadJob: Job? = null
    private var pausedByFocusLoss = false
    private var currentName: String? = null

    /** Widget en cours de chargement ou de lecture (`null` à l'arrêt). */
    private var activeWidgetId: Int? = null
    private var lastStartId = 0

    /** Incrémenté à chaque changement de lecture, pour ignorer un chargement périmé. */
    private var generation = 0

    /** Vrai après une pause : le focus audio est gardé quand le service s'arrête. */
    private var keepFocusOnDestroy = false

    private val focusListener =
        object : AudioFocusController.Listener {
            override fun onFocusLost() {
                // Une autre application joue : on se met en pause (le focus est déjà perdu).
                if (activeWidgetId != null) pauseCurrent()
            }

            override fun onFocusPaused() {
                if (player.pause()) pausedByFocusLoss = true
            }

            override fun onFocusResumed() {
                if (pausedByFocusLoss) player.resume()
                pausedByFocusLoss = false
            }
        }

    /** Casque débranché ou déconnecté : pause, plutôt que de continuer sur le haut-parleur. */
    private val noisyReceiver = NoisyAudioReceiver { if (activeWidgetId != null) pauseCurrent() }

    private val activePlayback =
        object : ActivePlayback {
            override val widgetId: Int? get() = activeWidgetId

            override fun pause() {
                if (activeWidgetId != null) pauseCurrent()
            }

            override fun stop() = stopPlayback()
        }

    override fun onCreate() {
        super.onCreate()
        player.onEnded = ::onPlaylistEnded
        focus.listener = focusListener
        memory.activePlayback = activePlayback
        noisyReceiver.register(this)
        notification.ensureChannel()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        lastStartId = startId
        val widgetId = intent?.getIntExtra(PlaybackIntents.EXTRA_APP_WIDGET_ID, NO_WIDGET) ?: NO_WIDGET
        when (intent?.action) {
            PlaybackIntents.ACTION_TAP -> {
                // Démarré par startForegroundService : startForeground est obligatoire, tout de suite.
                goForeground(if (activeWidgetId == widgetId) currentName else null)
                val action =
                    memory.tapPolicy.onTap(
                        widgetId = widgetId,
                        nowMs = SystemClock.elapsedRealtime(),
                        isPlayingThisWidget = activeWidgetId == widgetId,
                    )
                when (action) {
                    TapAction.PAUSE -> pauseCurrent()
                    TapAction.RESUME_OR_START -> play(widgetId, restart = false)
                    TapAction.RESTART -> play(widgetId, restart = true)
                }
            }

            PlaybackIntents.ACTION_RESUME -> {
                goForeground(null)
                play(widgetId, restart = false)
            }

            PlaybackIntents.ACTION_STOP -> {
                val target = if (widgetId != NO_WIDGET) widgetId else activeWidgetId
                target?.let {
                    memory.clear(it)
                    progress.clear(it)
                }
                activeWidgetId?.let(progress::clear)
                stopPlayback()
            }

            else -> if (playing == null) stopSelf(startId)
        }
        return START_NOT_STICKY
    }

    /**
     * Lance la playlist de [widgetId] : depuis le début si [restart], sinon à la
     * position mémorisée (si la playlist n'a pas changé depuis).
     */
    private fun play(widgetId: Int, restart: Boolean) {
        val gen = ++generation
        loadJob?.cancel()
        progressTracker.stop()
        // Un autre widget jouait : on garde sa position pour une reprise ultérieure.
        if (playing?.widgetId != widgetId) saveCurrentPosition()
        stopPlayer()
        if (activeWidgetId != widgetId) currentName = null
        activeWidgetId = widgetId
        memory.pausedWidgetId = null
        keepFocusOnDestroy = false
        loadJob =
            scope.launch {
                val settings = widgetRepository.getSettings(widgetId)
                if (gen != generation) return@launch
                val playlist = settings?.playlist.orEmpty()
                if (settings == null || playlist.isEmpty()) {
                    memory.clear(widgetId)
                    progress.clear(widgetId)
                    stopPlayback()
                    return@launch
                }
                val resumable = memory.get(widgetId)?.applicableTo(playlist.map { it.id })
                currentName = settings.displayName
                if (!focus.request()) {
                    onFocusRefused(widgetId, resumable)
                    return@launch
                }
                val saved = if (restart) null else resumable
                memory.clear(widgetId)
                goForeground(currentName)
                val start = saved?.position ?: TrackPosition(index = 0, positionMs = 0)
                playing = Playing(widgetId, playlist)
                progress.report(widgetId, playlist, start, isPlaying = true)
                player.play(playlist.map(libraryRepository::fileOf), start.index, start.positionMs)
                progressTracker.start(widgetId, playlist)
            }
    }

    /** Android refuse le son (ex. appel en cours) : un widget en pause le reste, sans perdre sa position. */
    private fun onFocusRefused(widgetId: Int, resumable: SavedPosition?) {
        if (resumable != null) {
            pauseCurrent()
        } else {
            memory.clear(widgetId)
            progress.clear(widgetId)
            stopPlayback()
        }
    }

    /** Liste terminée : le prochain appui repartira du début. */
    private fun onPlaylistEnded() {
        playing?.let { (widgetId, playlist) ->
            memory.clear(widgetId)
            progress.complete(widgetId, playlist)
        }
        stopPlayback()
    }

    /** Mémorise la position du widget en cours et y fige son cercle, sans arrêter la lecture. */
    private fun saveCurrentPosition() {
        val (widgetId, playlist) = playing ?: return
        val position = player.position ?: return
        memory.save(widgetId, SavedPosition(playlist.map { it.id }, position))
        progress.report(widgetId, playlist, position, isPlaying = false)
    }

    /** Met en pause : position mémorisée, notification « En pause » conservée, service arrêté. */
    private fun pauseCurrent() {
        val widgetId = activeWidgetId
        if (widgetId == null) {
            stopPlayback()
            return
        }
        // Pendant le chargement, rien n'est encore lu : la position mémorisée précédente reste valable.
        saveCurrentPosition()
        generation++
        loadJob?.cancel()
        progressTracker.stop()
        stopPlayer()
        activeWidgetId = null
        memory.pausedWidgetId = widgetId
        // Le focus est gardé : la musique des autres applications reste en pause.
        keepFocusOnDestroy = true
        notification.showPaused(currentName, widgetId)
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_DETACH)
        stopSelf(lastStartId)
    }

    /** Arrête tout : lecture, focus audio, notification et service. */
    private fun stopPlayback() {
        keepFocusOnDestroy = false
        generation++
        loadJob?.cancel()
        progressTracker.stop()
        stopPlayer()
        activeWidgetId = null
        memory.pausedWidgetId = null
        focus.abandon()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        // La notification « En pause » d'une instance précédente n'est pas liée à ce service.
        notification.cancel()
        stopSelf(lastStartId)
    }

    private fun stopPlayer() {
        pausedByFocusLoss = false
        playing = null
        player.stop()
    }

    private fun goForeground(widgetName: String?) {
        ServiceCompat.startForeground(
            this,
            PlaybackNotification.ID,
            notification.build(widgetName, activeWidgetId ?: NO_WIDGET, paused = false),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
        )
    }

    override fun onDestroy() {
        generation++
        player.release()
        // Service détruit par Android en pleine lecture : la position est perdue, le cercle aussi.
        activeWidgetId?.let(progress::clear)
        unregisterReceiver(noisyReceiver)
        if (focus.listener === focusListener) focus.listener = null
        if (memory.activePlayback === activePlayback) memory.activePlayback = null
        if (!keepFocusOnDestroy) focus.abandon()
        scope.cancel()
        super.onDestroy()
    }

    private companion object {
        const val NO_WIDGET = -1
    }
}
