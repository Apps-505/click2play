package com.leclaude.click2play.media.playback

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.MediaPlayer
import android.net.Uri
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.leclaude.click2play.MainActivity
import com.leclaude.click2play.R
import com.leclaude.click2play.domain.repository.AudioLibraryRepository
import com.leclaude.click2play.domain.repository.WidgetRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

/**
 * Service de premier plan qui lit la playlist d'un widget.
 *
 * Démarré par l'appui sur un widget ([playIntent]) ; arrêté par le bouton Stop de
 * la notification ([ACTION_STOP]) ou à la fin de la liste. Les règles de file
 * sont décrites dans [PlaybackQueue].
 */
@AndroidEntryPoint
class PlaybackService : Service() {

    @Inject lateinit var widgetRepository: WidgetRepository

    @Inject lateinit var libraryRepository: AudioLibraryRepository

    private val scope: CoroutineScope = MainScope()
    private val queue = PlaybackQueue<File>()
    private var loadJob: Job? = null
    private var player: MediaPlayer? = null
    private var pausedByFocusLoss = false

    /** Incrémenté à chaque changement de lecture, pour ignorer les rappels périmés. */
    private var generation = 0

    private lateinit var focus: AudioFocusController

    override fun onCreate() {
        super.onCreate()
        focus = AudioFocusController(
            context = this,
            onLoss = ::stopPlayback,
            onPause = {
                player?.takeIf { it.isPlaying }?.let {
                    it.pause()
                    pausedByFocusLoss = true
                }
            },
            onResume = {
                if (pausedByFocusLoss) player?.start()
                pausedByFocusLoss = false
            },
        )
        ensureChannel(this)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY -> {
                // startForeground doit être appelé rapidement : notification provisoire,
                // complétée avec le nom du widget une fois la configuration lue.
                goForeground(widgetName = null)
                val widgetId = intent.getIntExtra(EXTRA_APP_WIDGET_ID, -1)
                startWidget(widgetId)
            }

            ACTION_STOP -> stopPlayback()
            else -> if (!queue.isActive) stopSelf(startId)
        }
        return START_NOT_STICKY
    }

    private fun startWidget(widgetId: Int) {
        val gen = ++generation
        loadJob?.cancel()
        releasePlayer()
        loadJob = scope.launch {
            val settings = widgetRepository.getSettings(widgetId)
            if (gen != generation) return@launch
            val files = settings?.playlist?.map { libraryRepository.fileOf(it) }.orEmpty()
            val first = queue.start(widgetId, files)
            if (settings == null || first == null || !focus.request()) {
                stopPlayback()
                return@launch
            }
            goForeground(settings.name)
            play(first, gen)
        }
    }

    private fun play(file: File, gen: Int) {
        releasePlayer()
        val mp = MediaPlayer()
        player = mp
        try {
            mp.setAudioAttributes(focus.attributes)
            mp.setDataSource(file.absolutePath)
            mp.setOnPreparedListener { if (gen == generation) it.start() }
            mp.setOnCompletionListener { onTrackEnded(gen) }
            mp.setOnErrorListener { _, what, extra ->
                Log.w(TAG, "Playback error $what/$extra on ${file.name}")
                onTrackEnded(gen)
                true
            }
            mp.prepareAsync()
        } catch (e: Exception) {
            Log.w(TAG, "Cannot play ${file.name}", e)
            onTrackEnded(gen)
        }
    }

    private fun onTrackEnded(gen: Int) {
        if (gen != generation) return
        val next = queue.next()
        if (next == null) stopPlayback() else play(next, gen)
    }

    /** Arrête tout : lecture, focus audio, notification et service. */
    private fun stopPlayback() {
        generation++
        loadJob?.cancel()
        releasePlayer()
        queue.clear()
        focus.abandon()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun releasePlayer() {
        pausedByFocusLoss = false
        player?.run {
            setOnCompletionListener(null)
            setOnErrorListener(null)
            runCatching { stop() }
            release()
        }
        player = null
    }

    private fun goForeground(widgetName: String?) {
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            buildNotification(widgetName),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
        )
    }

    private fun buildNotification(widgetName: String?): Notification {
        val stopIntent = PendingIntent.getService(
            this,
            0,
            Intent(this, PlaybackService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(widgetName ?: getString(R.string.app_name))
            .setContentText(getString(R.string.notification_playing))
            .setContentIntent(openApp)
            .setOngoing(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(R.drawable.ic_stop, getString(R.string.notification_stop), stopIntent)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    override fun onDestroy() {
        generation++
        releasePlayer()
        focus.abandon()
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "PlaybackService"
        private const val CHANNEL_ID = "playback"
        private const val NOTIFICATION_ID = 1

        const val ACTION_PLAY = "com.leclaude.click2play.action.PLAY"
        const val ACTION_STOP = "com.leclaude.click2play.action.STOP"
        const val EXTRA_APP_WIDGET_ID = "appWidgetId"

        /** Intention qui lance (ou relance du début) la playlist d'un widget. */
        fun playIntent(context: Context, appWidgetId: Int): Intent =
            Intent(context, PlaybackService::class.java)
                .setAction(ACTION_PLAY)
                // Donnée unique par widget : évite que deux widgets partagent le même PendingIntent.
                .setData(Uri.parse("click2play://widget/$appWidgetId"))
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
