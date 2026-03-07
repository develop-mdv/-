package com.example.eggtimer.services

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.eggtimer.R

class NotificationHelper(private val context: Context) {

    companion object {
        const val CHANNEL_ID = "timer_channel"
        private const val NOTIFICATION_ID = 1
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

    fun getNotification(timeString: String, stateText: String, pendingIntent: PendingIntent): Notification {
        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setContentTitle("ЯйцеТаймер: $timeString")
            .setContentText(stateText)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }

    fun updateNotification(timeString: String, stateText: String, pendingIntent: PendingIntent) {
        val notification = getNotification(timeString, stateText, pendingIntent)
        notificationManager.notify(NOTIFICATION_ID, notification)
    }

    fun cancelNotification() {
        notificationManager.cancel(NOTIFICATION_ID)
    }
}
