package com.leclaude.click2play.media.playback

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Bundle
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.leclaude.click2play.MainActivity
import com.leclaude.click2play.R
import com.leclaude.click2play.core.util.releaseQuietly
import com.leclaude.click2play.domain.model.AudioClip
import com.leclaude.click2play.domain.repository.AudioLibraryRepository
import com.leclaude.click2play.domain.repository.WidgetRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject

/**
 * Service de premier plan qui lit la playlist d'un widget.
 *
 * Intentions reçues :
 * - [ACTION_TAP] : appui sur un widget, interprété par [TapPolicy] (pause, reprise, relance) ;
 * - [ACTION_RESUME] : bouton Reprendre de la notification ;
 * - [ACTION_STOP] : bouton Arrêter de la notification (la position est oubliée).
 *
 * En pause, la position est gardée dans [PlaybackMemory], la notification reste
 * (avec Reprendre et Arrêter) et le service s'arrête.
 *
 * La progression affichée autour des widgets est transmise à [ProgressReporter].
 */
class PlaybackService : Service() {
    private val widgetRepository: WidgetRepository by inject()

    private val libraryRepository: AudioLibraryRepository by inject()

    private val memory: PlaybackMemory by inject()

    private val focus: AudioFocusController by inject()

    private val progress: ProgressReporter by inject()

    private val removedWidgetStopper: RemovedWidgetStopper by inject()

    private val scope: CoroutineScope = MainScope()
    private val queue = PlaybackQueue<AudioClip>()
    private var loadJob: Job? = null
    private var progressJob: Job? = null
    private var player: MediaPlayer? = null
    private var pausedByFocusLoss = false
    private var currentName: String? = null

    /** Widget en cours de chargement ou de lecture (`null` à l'arrêt). */
    private var activeWidgetId: Int? = null
    private var lastStartId = 0

    /** Incrémenté à chaque changement de lecture, pour ignorer les rappels périmés. */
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
                player?.takeIf { it.isPlaying }?.let {
                    it.pause()
                    pausedByFocusLoss = true
                }
            }

            override fun onFocusResumed() {
                if (pausedByFocusLoss) player?.start()
                pausedByFocusLoss = false
            }
        }

    /** Casque débranché ou déconnecté : pause, plutôt que de continuer sur le haut-parleur. */
    private val noisyReceiver =
        object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (activeWidgetId != null) pauseCurrent()
            }
        }

    private val activePlayback =
        object : RemovedWidgetStopper.ActivePlayback {
            override val widgetId: Int? get() = activeWidgetId

            override fun stop() = stopPlayback()
        }

    override fun onCreate() {
        super.onCreate()
        focus.listener = focusListener
        removedWidgetStopper.activePlayback = activePlayback
        ContextCompat.registerReceiver(
            this,
            noisyReceiver,
            IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        ensureChannel(this)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        lastStartId = startId
        val widgetId = intent?.getIntExtra(EXTRA_APP_WIDGET_ID, NO_WIDGET) ?: NO_WIDGET
        when (intent?.action) {
            ACTION_TAP -> {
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

            ACTION_RESUME -> {
                goForeground(null)
                play(widgetId, restart = false)
            }

            ACTION_STOP -> {
                val target = if (widgetId != NO_WIDGET) widgetId else activeWidgetId
                target?.let {
                    memory.clear(it)
                    progress.clear(it)
                }
                activeWidgetId?.let(progress::clear)
                stopPlayback()
            }

            else -> if (!queue.isActive) stopSelf(startId)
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
        progressJob?.cancel()
        // Un autre widget jouait : on garde sa position pour une reprise ultérieure.
        if (queue.appWidgetId != null && queue.appWidgetId != widgetId) saveCurrentPosition()
        releasePlayer()
        queue.clear()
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
                queue.startAt(widgetId, playlist, saved?.index ?: 0)
                goForeground(currentName)
                val startMs = saved?.positionMs ?: 0
                progress.report(widgetId, playlist, queue.index, startMs, isPlaying = true)
                trackProgress(widgetId)
                playCurrent(gen, startMs)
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

    /** Fait avancer le cercle du widget tant que le son avance, écran allumé seulement. */
    private fun trackProgress(widgetId: Int) {
        val power = getSystemService(PowerManager::class.java)
        progressJob?.cancel()
        progressJob =
            scope.launch {
                while (isActive) {
                    delay(PROGRESS_INTERVAL_MS)
                    if (!power.isInteractive) continue
                    // Rien pendant le chargement d'un fichier ou une coupure passagère du son.
                    val position = runCatching { player?.takeIf { it.isPlaying }?.currentPosition }.getOrNull()
                    if (position != null) {
                        progress.report(widgetId, queue.items, queue.index, position, isPlaying = true)
                    }
                }
            }
    }

    @Suppress("TooGenericExceptionCaught")
    private fun playCurrent(gen: Int, startMs: Int) {
        val clip = queue.current ?: return stopPlayback()
        releasePlayer()
        val file = libraryRepository.fileOf(clip)
        val mp = MediaPlayer()
        player = mp
        try {
            mp.setAudioAttributes(focus.attributes)
            mp.setDataSource(file.absolutePath)
            mp.setOnPreparedListener {
                if (gen != generation) return@setOnPreparedListener
                if (startMs > 0) it.seekTo(startMs.toLong(), MediaPlayer.SEEK_CLOSEST)
                it.start()
            }
            mp.setOnCompletionListener { onTrackEnded(gen) }
            mp.setOnErrorListener { _, what, extra ->
                Log.w(TAG, "Playback error $what/$extra on ${file.name}")
                onTrackEnded(gen)
                true
            }
            mp.prepareAsync()
        } catch (e: Exception) {
            // Frontière : MediaPlayer peut lever plusieurs types d'exceptions ; un fichier illisible est sauté.
            Log.w(TAG, "Cannot play ${file.name}", e)
            onTrackEnded(gen)
        }
    }

    private fun onTrackEnded(gen: Int) {
        if (gen != generation) return
        val widgetId = queue.appWidgetId
        val playlist = queue.items
        if (queue.next() == null) {
            // Liste terminée : le prochain appui repartira du début.
            widgetId?.let {
                memory.clear(it)
                progress.complete(it, playlist)
            }
            stopPlayback()
        } else {
            playCurrent(gen, startMs = 0)
        }
    }

    /** Mémorise la position du widget en cours et y fige son cercle, sans arrêter la lecture. */
    private fun saveCurrentPosition() {
        val widgetId = queue.appWidgetId ?: return
        val position = runCatching { player?.currentPosition }.getOrNull() ?: 0
        memory.save(widgetId, SavedPosition(queue.items.map { it.id }, queue.index, position))
        progress.report(widgetId, queue.items, queue.index, position, isPlaying = false)
    }

    /** Met en pause : position mémorisée, notification « En pause » conservée, service arrêté. */
    private fun pauseCurrent() {
        val widgetId = activeWidgetId
        if (widgetId == null) {
            stopPlayback()
            return
        }
        // Pendant le chargement, la file est vide : la position mémorisée précédente reste valable.
        saveCurrentPosition()
        generation++
        loadJob?.cancel()
        progressJob?.cancel()
        releasePlayer()
        queue.clear()
        activeWidgetId = null
        memory.pausedWidgetId = widgetId
        // Le focus est gardé : la musique des autres applications reste en pause.
        keepFocusOnDestroy = true
        getSystemService(NotificationManager::class.java)
            .notify(NOTIFICATION_ID, buildNotification(currentName, widgetId, paused = true))
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_DETACH)
        stopSelf(lastStartId)
    }

    /** Arrête tout : lecture, focus audio, notification et service. */
    private fun stopPlayback() {
        keepFocusOnDestroy = false
        generation++
        loadJob?.cancel()
        progressJob?.cancel()
        releasePlayer()
        queue.clear()
        activeWidgetId = null
        memory.pausedWidgetId = null
        focus.abandon()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        // La notification « En pause » d'une instance précédente n'est pas liée à ce service.
        getSystemService(NotificationManager::class.java).cancel(NOTIFICATION_ID)
        stopSelf(lastStartId)
    }

    private fun releasePlayer() {
        pausedByFocusLoss = false
        player?.run {
            setOnCompletionListener(null)
            setOnErrorListener(null)
            setOnPreparedListener(null)
            releaseQuietly { stop() }
            release()
        }
        player = null
    }

    private fun goForeground(widgetName: String?) {
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            buildNotification(widgetName, activeWidgetId ?: NO_WIDGET, paused = false),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
        )
    }

    private fun buildNotification(widgetName: String?, widgetId: Int, paused: Boolean): Notification {
        val openApp =
            PendingIntent.getActivity(
                this,
                0,
                Intent(this, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE,
            )
        val builder =
            NotificationCompat
                .Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(widgetName?.takeIf { it.isNotBlank() } ?: getString(R.string.app_name))
                .setContentText(getString(if (paused) R.string.notification_paused else R.string.notification_playing))
                .setContentIntent(openApp)
                .addExtras(Bundle().apply { putInt(EXTRA_APP_WIDGET_ID, widgetId) })
                .setOngoing(!paused)
                .setSilent(true)
                .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
        if (paused) {
            val resume =
                PendingIntent.getForegroundService(
                    this,
                    0,
                    actionIntent(this, ACTION_RESUME, widgetId),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
            builder.addAction(R.drawable.ic_play, getString(R.string.notification_resume), resume)
        }
        val stop =
            PendingIntent.getService(
                this,
                0,
                actionIntent(this, ACTION_STOP, widgetId),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
        builder.addAction(R.drawable.ic_stop, getString(R.string.notification_stop), stop)
        return builder.build()
    }

    override fun onDestroy() {
        generation++
        releasePlayer()
        // Service détruit par Android en pleine lecture : la position est perdue, le cercle aussi.
        activeWidgetId?.let(progress::clear)
        unregisterReceiver(noisyReceiver)
        if (focus.listener === focusListener) focus.listener = null
        if (removedWidgetStopper.activePlayback === activePlayback) removedWidgetStopper.activePlayback = null
        if (!keepFocusOnDestroy) focus.abandon()
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "PlaybackService"
        private const val CHANNEL_ID = "playback"
        private const val NO_WIDGET = -1
        private const val PROGRESS_INTERVAL_MS = 500L

        const val NOTIFICATION_ID = 1
        const val ACTION_TAP = "com.leclaude.click2play.action.TAP"
        const val ACTION_RESUME = "com.leclaude.click2play.action.RESUME"
        const val ACTION_STOP = "com.leclaude.click2play.action.STOP"
        const val EXTRA_APP_WIDGET_ID = "appWidgetId"

        /** Intention envoyée par l'appui sur un widget. */
        fun tapIntent(context: Context, appWidgetId: Int): Intent = actionIntent(context, ACTION_TAP, appWidgetId)

        private fun actionIntent(context: Context, action: String, appWidgetId: Int): Intent =
            Intent(context, PlaybackService::class.java)
                .setAction(action)
                // Donnée unique par widget et par action : chaque PendingIntent reste distinct.
                .setData("click2play://widget/$appWidgetId/$action".toUri())
                .putExtra(EXTRA_APP_WIDGET_ID, appWidgetId)

        private fun ensureChannel(context: Context) {
            val manager = context.getSystemService(NotificationManager::class.java)
            if (manager.getNotificationChannel(CHANNEL_ID) != null) return
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.notification_channel_playback),
                    NotificationManager.IMPORTANCE_LOW,
                ),
            )
        }
    }
}
