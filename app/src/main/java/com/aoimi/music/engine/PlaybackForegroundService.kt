package com.aoimi.music.engine

import android.app.ActivityManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.aoimi.music.log.Log
import com.aoimi.music.log.LogTag
import com.aoimi.music.nativeutils.SongInfo
import com.aoimi.music.playback.MusicPlayerEngine
import com.aoimi.music.player.api.PlaybackLoadPhase
import com.aoimi.music.ui.desktoplyrics.DesktopLyricsOverlayService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

class PlaybackForegroundService : LifecycleService() {
    private lateinit var notificationManager: NotificationManager
    private val notificationFactory = PlaybackNotificationFactory()

    private var currentSong: SongInfo? = null
    private var isPlaying = false
    private var loadPhase = PlaybackLoadPhase.IDLE
    private var isForegroundStarted = false
    private var coverBitmap: Bitmap? = null
    private var coverUrl: String? = null
    private var coverLoadJob: Job? = null
    private var isDesktopLyricsActive = false
    private var isDesktopLyricsLocked = false

    override fun onCreate() {
        super.onCreate()
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationFactory.createChannel(this)
        currentSong = MusicPlayerEngine.currentSong.value
        isPlaying = MusicPlayerEngine.isPlaying.value
        loadPhase = MusicPlayerEngine.playbackLoadPhase.value
        isDesktopLyricsActive = DesktopLyricsOverlayService.overlayActive.value
        isDesktopLyricsLocked = DesktopLyricsOverlayService.overlayLocked.value
        loadCover(currentSong?.coverUrl)
        observePlaybackState()
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        
        super.onStartCommand(intent, flags, startId)
        when (intent?.action) {
            ACTION_PREVIOUS -> MusicPlayerEngine.playPrevious()
            ACTION_TOGGLE_PLAY_PAUSE -> MusicPlayerEngine.togglePlayPause()
            ACTION_NEXT -> MusicPlayerEngine.playNext()
            ACTION_TOGGLE_DESKTOP_LYRICS -> handleDesktopLyricsAction()
            ACTION_CLOSE -> {
                exitApplication()
                return START_NOT_STICKY
            }

            ACTION_STOP_SERVICE -> {
                stopSelfSafely()
                return START_NOT_STICKY
            }
        }

        updateNotification(forceStartForeground = true)
        return START_STICKY
    }

    override fun onDestroy() {
        coverLoadJob?.cancel()
        super.onDestroy()
    }

    private fun observePlaybackState() {
        lifecycleScope.launch {
            MusicPlayerEngine.currentSong.collect { song ->
                currentSong = song
                loadCover(song?.coverUrl)
                if (song == null && loadPhase == PlaybackLoadPhase.IDLE) {
                    stopSelfSafely()
                } else {
                    updateNotification()
                }
            }
        }
        lifecycleScope.launch {
            MusicPlayerEngine.isPlaying.collect { playing ->
                isPlaying = playing
                updateNotification()
            }
        }
        lifecycleScope.launch {
            MusicPlayerEngine.playbackLoadPhase.collect { phase ->
                loadPhase = phase
                if (currentSong == null && phase == PlaybackLoadPhase.IDLE) {
                    stopSelfSafely()
                } else {
                    updateNotification()
                }
            }
        }
        lifecycleScope.launch {
            DesktopLyricsOverlayService.overlayActive.collect { active ->
                isDesktopLyricsActive = active
                updateNotification()
            }
        }
        lifecycleScope.launch {
            DesktopLyricsOverlayService.overlayLocked.collect { locked ->
                isDesktopLyricsLocked = locked
                updateNotification()
            }
        }
    }

    private fun loadCover(rawCoverUrl: String?) {
        val normalizedUrl = rawCoverUrl?.replace("`", "")?.trim()?.takeIf { it.isNotEmpty() }
        if (coverUrl == normalizedUrl) {
            return
        }
        coverLoadJob?.cancel()
        coverUrl = normalizedUrl
        coverBitmap = null
        MusicPlayerEngine.updateNotificationArtwork(null)
        updateNotification()
        if (normalizedUrl == null) return

        val coverArtSize = (resources.displayMetrics.density * 64f).roundToInt()
        val coverArtCornerRadius = (resources.displayMetrics.density * 16f).roundToInt()

        coverLoadJob =
            lifecycleScope.launch(Dispatchers.IO) {
                
                val bitmap =
                    com.aoimi.music.core.image.CoverBitmap.square(
                        applicationContext,
                        normalizedUrl,
                        coverArtSize,
                        coverArtCornerRadius,
                    )
                withContext(Dispatchers.Main) {
                    if (coverUrl == normalizedUrl) {
                        coverBitmap = bitmap
                        MusicPlayerEngine.updateNotificationArtwork(bitmap)
                        updateNotification()
                    }
                }
            }
    }

    private fun updateNotification(forceStartForeground: Boolean = false) {
        val notification =
            notificationFactory.build(
                this,
                currentSong,
                isPlaying,
                loadPhase,
                coverBitmap,
                isDesktopLyricsActive,
                isDesktopLyricsLocked,
                MusicPlayerEngine.mediaSessionToken(),
                notificationActions,
            )
        if (!isForegroundStarted || forceStartForeground) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            isForegroundStarted = true
        } else {
            notificationManager.notify(NOTIFICATION_ID, notification)
        }
    }

    private fun stopSelfSafely() {
        running = false
        if (isForegroundStarted) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            isForegroundStarted = false
        }
        stopSelf()
    }

    private fun handleDesktopLyricsAction() {
        if (isDesktopLyricsLocked) {
            startService(
                Intent(this, DesktopLyricsOverlayService::class.java).apply {
                    action = DesktopLyricsOverlayService.ACTION_UNLOCK
                },
            )
            return
        }
        if (Settings.canDrawOverlays(this)) {
            startService(
                Intent(this, DesktopLyricsOverlayService::class.java).apply {
                    action = DesktopLyricsOverlayService.ACTION_SHOW
                },
            )
            return
        }
        startActivity(
            Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName"),
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
        )
    }

    private fun exitApplication() {
        startService(
            Intent(this, DesktopLyricsOverlayService::class.java).apply {
                action = DesktopLyricsOverlayService.ACTION_CLOSE
            },
        )
        MusicPlayerEngine.stop()
        stopSelfSafely()

        val activityManager = getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        activityManager?.appTasks?.forEach { task ->
            task.finishAndRemoveTask()
        }
    }

    companion object {
        private const val NOTIFICATION_ID = 4108

        private const val ACTION_PREVIOUS = "com.aoimi.music.playback.PREVIOUS"
        private const val ACTION_TOGGLE_PLAY_PAUSE = "com.aoimi.music.playback.TOGGLE"
        private const val ACTION_NEXT = "com.aoimi.music.playback.NEXT"
        private const val ACTION_TOGGLE_DESKTOP_LYRICS = "com.aoimi.music.playback.DESKTOP_LYRICS"
        private const val ACTION_CLOSE = "com.aoimi.music.playback.CLOSE"
        private const val ACTION_STOP_SERVICE = "com.aoimi.music.playback.STOP_SERVICE"

        private val notificationActions =
            PlaybackNotificationFactory.Actions(
                ACTION_PREVIOUS,
                ACTION_TOGGLE_PLAY_PAUSE,
                ACTION_NEXT,
                ACTION_TOGGLE_DESKTOP_LYRICS,
                ACTION_CLOSE,
            )

        @Volatile
        private var running = false

        fun isRunning(): Boolean = running

        fun startOrUpdate(context: Context) {
            running = true
            val intent = Intent(context, PlaybackForegroundService::class.java)
            runCatching {
                ContextCompat.startForegroundService(context, intent)
            }.onFailure { e ->
                Log.e(LogTag.ENGINE, "startOrUpdate foreground service failed", e)
            }
        }

        fun stopService(context: Context) {
            val intent =
                Intent(context, PlaybackForegroundService::class.java).apply {
                    action = ACTION_STOP_SERVICE
                }
            runCatching {
                context.startService(intent)
            }.onFailure { e ->
                Log.e(LogTag.ENGINE, "stopService failed", e)
            }
        }
    }
}
