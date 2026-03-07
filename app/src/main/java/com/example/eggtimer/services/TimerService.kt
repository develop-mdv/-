package com.example.eggtimer.services

import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.media.MediaPlayer
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.Build
import android.content.Context
import android.content.pm.ServiceInfo
import dagger.hilt.android.AndroidEntryPoint
import com.example.eggtimer.R
import com.example.eggtimer.domain.models.TimerState
import com.example.eggtimer.domain.repositories.SettingsRepository
import com.example.eggtimer.domain.repositories.TimerManager
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import javax.inject.Inject

@AndroidEntryPoint
class TimerService : Service() {

    @Inject
    lateinit var timerManager: TimerManager

    @Inject
    lateinit var settingsRepository: SettingsRepository

    private lateinit var notificationHelper: NotificationHelper
    private var mediaPlayerRunning: MediaPlayer? = null
    private var mediaPlayerDone: MediaPlayer? = null
    private var vibrator: Vibrator? = null

    private val serviceJob = Job()
    private val serviceScope = CoroutineScope(Dispatchers.Main + serviceJob)

    override fun onCreate() {
        super.onCreate()
        notificationHelper = NotificationHelper(this)
        vibrator = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        
        mediaPlayerRunning = MediaPlayer.create(this, R.raw.timer_kitchen)
        mediaPlayerRunning?.isLooping = true
        mediaPlayerRunning?.setVolume(1.0f, 1.0f)
        
        mediaPlayerDone = MediaPlayer.create(this, R.raw.timer_done)
        mediaPlayerDone?.setVolume(1.0f, 1.0f)

        observeTimerState()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val pendingIntent = getPendingIntent()
        val notification = notificationHelper.getNotification("Запуск...", "Таймер готовится", pendingIntent)
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(1, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(1, notification)
        }
        
        return START_STICKY
    }

    private fun observeTimerState() {
        serviceScope.launch {
            try {
                timerManager.timerState.collect { state ->
                    try {
                        val pendingIntent = getPendingIntent()
                        val presetName = timerManager.currentPreset.value?.let { getString(it.titleResId) } ?: ""

                        when (state) {
                            is TimerState.Running -> {
                                val soundEnabled = settingsRepository.isSoundEnabled.first()
                                if (soundEnabled && mediaPlayerRunning?.isPlaying == false) {
                                    mediaPlayerRunning?.start()
                                } else if (!soundEnabled && mediaPlayerRunning?.isPlaying == true) {
                                    mediaPlayerRunning?.pause()
                                }
                                val timeStr = formatTime(state.timeRemainingSeconds)
                                notificationHelper.updateNotification(timeStr, presetName, pendingIntent)
                            }
                            is TimerState.Paused -> {
                                mediaPlayerRunning?.pause()
                                val timeStr = formatTime(state.timeRemainingSeconds)
                                notificationHelper.updateNotification(timeStr, "Пауза - $presetName", pendingIntent)
                            }
                            is TimerState.Finished -> {
                                try {
                                    mediaPlayerRunning?.pause()
                                } catch (_: Exception) {}
                                try {
                                    val soundEnabled = settingsRepository.isSoundEnabled.first()
                                    if (soundEnabled) {
                                        mediaPlayerDone?.seekTo(0)
                                        mediaPlayerDone?.start()
                                        vibrateOnce()
                                    }
                                } catch (_: Exception) {}
                                notificationHelper.updateNotification("00:00", "\uD83C\uDF89 $presetName готов!", pendingIntent)
                            }
                            is TimerState.Idle -> {
                                try {
                                    mediaPlayerRunning?.pause()
                                } catch (_: Exception) {}
                                notificationHelper.cancelNotification()
                                stopSelf()
                            }
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("TimerService", "Error in state handler: ${e.message}", e)
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("TimerService", "Error in observer: ${e.message}", e)
            }
        }
    }

    private fun getPendingIntent(): PendingIntent {
        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        return PendingIntent.getActivity(this, 0, launchIntent, flags)
    }

    private fun formatTime(totalSeconds: Int): String {
        val min = totalSeconds / 60
        val sec = totalSeconds % 60
        return String.format("%02d:%02d", min, sec)
    }

    private fun vibrateOnce() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator?.vibrate(VibrationEffect.createOneShot(1000, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vibrator?.vibrate(1000)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceJob.cancel()
        mediaPlayerRunning?.release()
        mediaPlayerDone?.release()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
