package com.aoimi.music.engine

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.media.session.MediaSession
import android.support.v4.media.session.MediaSessionCompat
import android.text.TextPaint
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.IconCompat
import com.aoimi.music.core.res.R
import com.aoimi.music.nativeutils.SongInfo
import com.aoimi.music.player.api.PlaybackLoadPhase
import com.aoimi.music.ui.main.MainActivity
import com.aoimi.music.ui.util.dpToPx
import androidx.media.app.NotificationCompat as MediaAppNotificationCompat

internal class PlaybackNotificationFactory {
    
    data class Actions(
        val previous: String,
        val togglePlayPause: String,
        val next: String,
        val toggleDesktopLyrics: String,
        val close: String,
    )

    private val actionBitmapCache = HashMap<Int, Bitmap>()
    private var desktopLyricsBitmapKey = Int.MIN_VALUE
    private var desktopLyricsBitmap: Bitmap? = null

    fun createChannel(context: Context) {
        val channel =
            NotificationChannel(
                CHANNEL_ID,
                "Music playback",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Playback notification and foreground service"
                setShowBadge(false)
            }
        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.createNotificationChannel(channel)
    }

    fun build(
        context: Context,
        song: SongInfo?,
        isPlaying: Boolean,
        loadPhase: PlaybackLoadPhase,
        coverBitmap: Bitmap?,
        isDesktopLyricsActive: Boolean,
        isDesktopLyricsLocked: Boolean,
        mediaSessionToken: MediaSession.Token?,
        actions: Actions,
    ): Notification {
        val title =
            song?.title?.takeIf { it.isNotBlank() } ?: if (loadPhase != PlaybackLoadPhase.IDLE) "Loading" else "Title"
        val artist =
            song?.artist?.takeIf { it.isNotBlank() }
                ?: if (loadPhase != PlaybackLoadPhase.IDLE) "Preparing playback" else "Artist"

        val mediaStyle = MediaAppNotificationCompat.MediaStyle()
        mediaSessionToken?.let { token ->
            mediaStyle.setMediaSession(MediaSessionCompat.Token.fromToken(token))
        }
        
        mediaStyle.setShowActionsInCompactView(1, 2, 3)

        return NotificationCompat
            .Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_music_note)
            .setContentTitle(title)
            .setContentText(artist)
            .setLargeIcon(coverBitmap)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(true)
            .setOngoing(song != null || loadPhase != PlaybackLoadPhase.IDLE)
            .setShowWhen(false)
            .setSilent(true)
            .setContentIntent(mainActivityPendingIntent(context))
            .setDeleteIntent(servicePendingIntent(context, actions.close, 4))
            .addAction(desktopLyricsAction(context, isDesktopLyricsActive, isDesktopLyricsLocked, actions))
            .addAction(
                roundedAction(
                    context,
                    R.drawable.ic_skip_previous,
                    "Previous",
                    servicePendingIntent(context, actions.previous, 1),
                ),
            ).addAction(
                roundedAction(
                    context,
                    if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play_arrow,
                    if (isPlaying) "Pause" else "Play",
                    servicePendingIntent(context, actions.togglePlayPause, 2),
                ),
            ).addAction(
                roundedAction(
                    context,
                    R.drawable.ic_skip_next,
                    "Next",
                    servicePendingIntent(context, actions.next, 3),
                ),
            ).addAction(
                roundedAction(
                    context,
                    R.drawable.ic_close,
                    "Close",
                    servicePendingIntent(context, actions.close, 5),
                ),
            ).setStyle(mediaStyle)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    private fun desktopLyricsAction(
        context: Context,
        isDesktopLyricsActive: Boolean,
        isDesktopLyricsLocked: Boolean,
        actions: Actions,
    ): NotificationCompat.Action {
        val title = if (isDesktopLyricsLocked) "Unlock desktop lyrics" else "Desktop lyrics"
        return NotificationCompat.Action
            .Builder(
                IconCompat.createWithBitmap(
                    createDesktopLyricsActionBitmap(context, isDesktopLyricsActive, isDesktopLyricsLocked),
                ),
                title,
                servicePendingIntent(context, actions.toggleDesktopLyrics, 12),
            ).build()
    }

    private fun roundedAction(
        context: Context,
        drawableRes: Int,
        title: String,
        pendingIntent: PendingIntent,
    ): NotificationCompat.Action =
        NotificationCompat.Action
            .Builder(
                IconCompat.createWithBitmap(createRoundedActionBitmap(context, drawableRes)),
                title,
                pendingIntent,
            ).build()

    private fun createRoundedActionBitmap(
        context: Context,
        drawableRes: Int,
    ): Bitmap {
        actionBitmapCache[drawableRes]?.let { return it }
        val built = buildRoundedActionBitmap(context, drawableRes)
        actionBitmapCache[drawableRes] = built
        return built
    }

    private fun buildRoundedActionBitmap(
        context: Context,
        drawableRes: Int,
    ): Bitmap {
        val size = dpToPx(context.resources.displayMetrics.density, 34)
        val inset = dpToPx(context.resources.displayMetrics.density, 8)
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val backgroundPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0x1F111827
            }
        val backgroundRect = RectF(0f, 0f, size.toFloat(), size.toFloat())
        canvas.drawRoundRect(backgroundRect, size * 0.38f, size * 0.38f, backgroundPaint)
        ContextCompat.getDrawable(context, drawableRes)?.mutate()?.let { drawable ->
            drawable.setTint(0xFF111827.toInt())
            drawable.setBounds(inset, inset, size - inset, size - inset)
            drawable.draw(canvas)
        }
        return bitmap
    }

    private fun createDesktopLyricsActionBitmap(
        context: Context,
        isDesktopLyricsActive: Boolean,
        isDesktopLyricsLocked: Boolean,
    ): Bitmap {
        val key = (if (isDesktopLyricsLocked) 1 else 0) or (if (isDesktopLyricsActive) 2 else 0)
        desktopLyricsBitmap?.takeIf { desktopLyricsBitmapKey == key }?.let { return it }
        val built = buildDesktopLyricsActionBitmap(context, isDesktopLyricsActive, isDesktopLyricsLocked)
        desktopLyricsBitmap = built
        desktopLyricsBitmapKey = key
        return built
    }

    private fun buildDesktopLyricsActionBitmap(
        context: Context,
        isDesktopLyricsActive: Boolean,
        isDesktopLyricsLocked: Boolean,
    ): Bitmap {
        val size = dpToPx(context.resources.displayMetrics.density, 34)
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val backgroundPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (isDesktopLyricsLocked) 0x26111827 else 0x1F2563EB
            }
        val backgroundRect = RectF(0f, 0f, size.toFloat(), size.toFloat())
        canvas.drawRoundRect(backgroundRect, size * 0.38f, size * 0.38f, backgroundPaint)
        if (isDesktopLyricsLocked) {
            val inset = dpToPx(context.resources.displayMetrics.density, 7)
            ContextCompat.getDrawable(context, R.drawable.ic_lock_material)?.mutate()?.let { drawable ->
                drawable.setTint(0xFF111827.toInt())
                drawable.setBounds(inset, inset, size - inset, size - inset)
                drawable.draw(canvas)
            }
            return bitmap
        }
        val textPaint =
            TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (isDesktopLyricsActive) 0xFF1D4ED8.toInt() else 0xFF111827.toInt()
                textAlign = Paint.Align.CENTER
                textSize = dpToPx(context.resources.displayMetrics.density, 16).toFloat()
                isFakeBoldText = true
            }
        val baseline = size / 2f - (textPaint.ascent() + textPaint.descent()) / 2f
        canvas.drawText("L", size / 2f, baseline, textPaint)
        if (isDesktopLyricsActive) {
            val badgeRadius = dpToPx(context.resources.displayMetrics.density, 5).toFloat()
            val badgeCenterX = size - badgeRadius - dpToPx(context.resources.displayMetrics.density, 2)
            val badgeCenterY = size - badgeRadius - dpToPx(context.resources.displayMetrics.density, 2)
            val badgePaint =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFF2563EB.toInt()
                }
            val badgeStrokePaint =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFFFFFFFF.toInt()
                    style = Paint.Style.STROKE
                    strokeWidth = dpToPx(context.resources.displayMetrics.density, 1).toFloat()
                }
            val checkPaint =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFFFFFFFF.toInt()
                    style = Paint.Style.STROKE
                    strokeWidth = dpToPx(context.resources.displayMetrics.density, 1).toFloat()
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                }
            canvas.drawCircle(badgeCenterX, badgeCenterY, badgeRadius, badgePaint)
            canvas.drawCircle(badgeCenterX, badgeCenterY, badgeRadius, badgeStrokePaint)
            canvas.drawLine(
                badgeCenterX - badgeRadius * 0.45f,
                badgeCenterY + badgeRadius * 0.05f,
                badgeCenterX - badgeRadius * 0.1f,
                badgeCenterY + badgeRadius * 0.4f,
                checkPaint,
            )
            canvas.drawLine(
                badgeCenterX - badgeRadius * 0.1f,
                badgeCenterY + badgeRadius * 0.4f,
                badgeCenterX + badgeRadius * 0.5f,
                badgeCenterY - badgeRadius * 0.3f,
                checkPaint,
            )
        }
        return bitmap
    }

    private fun servicePendingIntent(
        context: Context,
        action: String,
        requestCode: Int,
    ): PendingIntent {
        val intent =
            Intent(context, PlaybackForegroundService::class.java).apply {
                this.action = action
            }
        return PendingIntent.getService(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun mainActivityPendingIntent(context: Context): PendingIntent {
        val intent =
            Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
        return PendingIntent.getActivity(
            context,
            11,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    companion object {
        private const val CHANNEL_ID = "aoimi_playback"
    }
}
