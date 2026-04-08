package ru.eggtimer.app.services

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Build
import android.support.v4.media.session.MediaSessionCompat
import androidx.core.app.NotificationCompat
import androidx.media.app.NotificationCompat as MediaNotificationCompat
import ru.eggtimer.app.R

class NotificationHelper(private val context: Context) {

    companion object {
        const val CHANNEL_ID = "timer_channel"
        const val NOTIFICATION_ID = 1

        const val ACTION_PAUSE = "ru.eggtimer.app.ACTION_PAUSE"
        const val ACTION_RESUME = "ru.eggtimer.app.ACTION_RESUME"
        const val ACTION_STOP = "ru.eggtimer.app.ACTION_STOP"
    }

    private val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    init {
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Egg Timer Notifications",
                NotificationManager.IMPORTANCE_LOW
            )
            channel.description = "Notifications for running timer"
            channel.setSound(null, null) // Sound is handled by MediaPlayer
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun createActionPendingIntent(action: String): PendingIntent {
        val intent = Intent(context, TimerService::class.java).apply {
            this.action = action
        }
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        return PendingIntent.getService(context, action.hashCode(), intent, flags)
    }

    fun buildRunningNotification(
        timeString: String,
        stateText: String,
        eggImageRes: Int,
        maxTime: Int,
        elapsedTime: Int,
        contentIntent: PendingIntent,
        mediaSessionToken: MediaSessionCompat.Token
    ): Notification {
        val largeIcon = BitmapFactory.decodeResource(context.resources, eggImageRes)

        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setContentTitle("⏱ $timeString")
            .setContentText(stateText)
            .setSmallIcon(R.drawable.ic_notification)
            .setLargeIcon(largeIcon)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setProgress(maxTime, elapsedTime, false)
            .setContentIntent(contentIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(
                R.drawable.ic_pause,
                "Пауза",
                createActionPendingIntent(ACTION_PAUSE)
            )
            .addAction(
                R.drawable.ic_stop,
                "Стоп",
                createActionPendingIntent(ACTION_STOP)
            )
            .setStyle(MediaNotificationCompat.MediaStyle()
                .setShowActionsInCompactView(0, 1) // Pause/stop in compact view
                .setMediaSession(mediaSessionToken)
            )
            .build()
    }

    fun buildPausedNotification(
        timeString: String,
        stateText: String,
        eggImageRes: Int,
        maxTime: Int,
        elapsedTime: Int,
        contentIntent: PendingIntent,
        mediaSessionToken: MediaSessionCompat.Token
    ): Notification {
        val largeIcon = BitmapFactory.decodeResource(context.resources, eggImageRes)

        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setContentTitle("⏸ $timeString")
            .setContentText(stateText)
            .setSmallIcon(R.drawable.ic_notification)
            .setLargeIcon(largeIcon)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setProgress(maxTime, elapsedTime, false)
            .setContentIntent(contentIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(
                R.drawable.ic_play,
                "Продолжить",
                createActionPendingIntent(ACTION_RESUME)
            )
            .addAction(
                R.drawable.ic_stop,
                "Стоп",
                createActionPendingIntent(ACTION_STOP)
            )
            .setStyle(MediaNotificationCompat.MediaStyle()
                .setShowActionsInCompactView(0, 1) // Play/stop in compact view
                .setMediaSession(mediaSessionToken)
            )
            .build()
    }

    fun buildFinishedNotification(
        stateText: String,
        eggImageRes: Int,
        contentIntent: PendingIntent
    ): Notification {
        val largeIcon = BitmapFactory.decodeResource(context.resources, eggImageRes)

        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setContentTitle("✅ Готово!")
            .setContentText(stateText)
            .setSmallIcon(R.drawable.ic_notification)
            .setLargeIcon(largeIcon)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(contentIntent)
            .setOngoing(false)
            .setAutoCancel(true)
            .addAction(
                R.drawable.ic_stop,
                "Закрыть",
                createActionPendingIntent(ACTION_STOP)
            )
            .build()
    }

    fun getNotification(timeString: String, stateText: String, pendingIntent: PendingIntent): Notification {
        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setContentTitle("ЯйцеТаймер: $timeString")
            .setContentText(stateText)
            .setSmallIcon(R.drawable.ic_notification)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }

    fun updateNotification(notification: Notification) {
        notificationManager.notify(NOTIFICATION_ID, notification)
    }

    fun cancelNotification() {
        notificationManager.cancel(NOTIFICATION_ID)
    }
}
