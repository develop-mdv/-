package ru.eggtimer.app.services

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
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import dagger.hilt.android.AndroidEntryPoint
import ru.eggtimer.app.R
import ru.eggtimer.app.domain.models.BoilPreset
import ru.eggtimer.app.domain.models.TimerState
import ru.eggtimer.app.domain.repositories.SettingsRepository
import ru.eggtimer.app.domain.repositories.TimerManager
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
    private var mediaSession: MediaSessionCompat? = null
    // Optimization to avoid decoding bitmaps constantly and causing GC overhead
    private val cachedEggBitmaps = mutableMapOf<Int, Bitmap>()
    private val blankBitmap by lazy { Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888) }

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

        mediaSession = MediaSessionCompat(this, "TimerService").apply {
            setCallback(object : MediaSessionCompat.Callback() {
                override fun onPlay() { timerManager.resumeTimer() }
                override fun onPause() { timerManager.pauseTimer() }
                override fun onStop() { timerManager.resetTimer() }
            })
            isActive = true
        }

        observeTimerState()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Handle notification action buttons
        when (intent?.action) {
            NotificationHelper.ACTION_PAUSE -> {
                timerManager.pauseTimer()
                return START_STICKY
            }
            NotificationHelper.ACTION_RESUME -> {
                timerManager.resumeTimer()
                return START_STICKY
            }
            NotificationHelper.ACTION_STOP -> {
                timerManager.resetTimer()
                return START_STICKY
            }
        }

        val pendingIntent = getPendingIntent()
        val notification = notificationHelper.getNotification("Запуск...", "Таймер готовится", pendingIntent)
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(1, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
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
                        val preset = timerManager.currentPreset.value
                        val presetName = preset?.let { getString(it.titleResId) } ?: ""
                        val eggImageRes = getEggImageRes(preset, state)

                        when (state) {
                            is TimerState.Running -> {
                                val soundEnabled = settingsRepository.isSoundEnabled.first()
                                if (soundEnabled && mediaPlayerRunning?.isPlaying == false) {
                                    mediaPlayerRunning?.start()
                                } else if (!soundEnabled && mediaPlayerRunning?.isPlaying == true) {
                                    mediaPlayerRunning?.pause()
                                }
                                val timeStr = formatTime(state.timeRemainingSeconds)
                                val elapsed = state.totalTimeSeconds - state.timeRemainingSeconds

                                updateMediaSession(presetName, state.totalTimeSeconds, elapsed, true, eggImageRes)
                                mediaSession?.sessionToken?.let { token ->
                                    val notification = notificationHelper.buildRunningNotification(
                                        timeStr, presetName, eggImageRes, state.totalTimeSeconds, elapsed, pendingIntent, token
                                    )
                                    notificationHelper.updateNotification(notification)
                                }
                            }
                            is TimerState.Paused -> {
                                mediaPlayerRunning?.pause()
                                val timeStr = formatTime(state.timeRemainingSeconds)
                                val elapsed = state.totalTimeSeconds - state.timeRemainingSeconds

                                updateMediaSession(presetName, state.totalTimeSeconds, elapsed, false, eggImageRes)
                                mediaSession?.sessionToken?.let { token ->
                                    val notification = notificationHelper.buildPausedNotification(
                                        timeStr, "⏸ Пауза — $presetName", eggImageRes, state.totalTimeSeconds, elapsed, pendingIntent, token
                                    )
                                    notificationHelper.updateNotification(notification)
                                }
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
                                val notification = notificationHelper.buildFinishedNotification(
                                    "🎉 $presetName готов!", eggImageRes, pendingIntent
                                )
                                notificationHelper.updateNotification(notification)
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

    private fun updateMediaSession(title: String, totalSeconds: Int, elapsedSeconds: Int, isRunning: Boolean, eggResId: Int) {
        mediaSession?.let { session ->
            val bitmap = getCachedBitmap(eggResId)
            val metadata = MediaMetadataCompat.Builder()
                .putString(MediaMetadataCompat.METADATA_KEY_TITLE, title)
                .putLong(MediaMetadataCompat.METADATA_KEY_DURATION, totalSeconds * 1000L)
                .putBitmap(MediaMetadataCompat.METADATA_KEY_ART, bitmap)
                // Set blank album art so system doesn't stretch transparent PNGs to lock screen background:
                .putBitmap(MediaMetadataCompat.METADATA_KEY_ALBUM_ART, blankBitmap)
                .build()
            session.setMetadata(metadata)

            val state = if (isRunning) PlaybackStateCompat.STATE_PLAYING else PlaybackStateCompat.STATE_PAUSED
            val speed = if (isRunning) 1f else 0f
            val playbackState = PlaybackStateCompat.Builder()
                .setState(state, elapsedSeconds * 1000L, speed)
                .setActions(PlaybackStateCompat.ACTION_PLAY_PAUSE or PlaybackStateCompat.ACTION_STOP or PlaybackStateCompat.ACTION_PAUSE or PlaybackStateCompat.ACTION_PLAY)
                .build()
            session.setPlaybackState(playbackState)
        }
    }

    private fun getCachedBitmap(resId: Int): Bitmap {
        return cachedEggBitmaps.getOrPut(resId) {
            BitmapFactory.decodeResource(resources, resId)
        }
    }

    private fun getEggImageRes(preset: BoilPreset?, state: TimerState): Int {
        if (preset == null) return R.drawable.egg_step_3

        val totalTime: Int
        val remaining: Int
        when (state) {
            is TimerState.Running -> {
                totalTime = state.totalTimeSeconds
                remaining = state.timeRemainingSeconds
            }
            is TimerState.Paused -> {
                totalTime = state.totalTimeSeconds
                remaining = state.timeRemainingSeconds
            }
            is TimerState.Finished -> return getImageForPreset(preset)
            is TimerState.Idle -> return R.drawable.egg_step_0
        }

        val elapsed = totalTime - remaining
        val progress = if (totalTime > 0) elapsed.toFloat() / totalTime else 0f
        val currentPreset = getCurrentStateForProgress(progress, preset)
        return getImageForPreset(currentPreset)
    }

    private fun getCurrentStateForProgress(progress: Float, targetPreset: BoilPreset): BoilPreset {
        val presetsInOrder = listOf(
            BoilPreset.RAW,
            BoilPreset.VERY_SOFT,
            BoilPreset.SOFT,
            BoilPreset.MEDIUM_SOFT,
            BoilPreset.MEDIUM,
            BoilPreset.MEDIUM_HARD,
            BoilPreset.HARD_SOFT,
            BoilPreset.HARD,
            BoilPreset.OVERCOOKED
        )
        val targetIndex = presetsInOrder.indexOf(targetPreset)
        if (targetIndex <= 0) return BoilPreset.RAW
        val safeProgress = progress.coerceIn(0f, 1f)
        if (safeProgress >= 1f) return targetPreset
        val segmentCount = targetIndex.toFloat()
        val currentIndex = kotlin.math.floor(safeProgress * segmentCount).toInt()
        return presetsInOrder.getOrElse(currentIndex) { targetPreset }
    }

    private fun getImageForPreset(preset: BoilPreset): Int {
        return when (preset) {
            BoilPreset.RAW -> R.drawable.egg_step_0
            BoilPreset.VERY_SOFT -> R.drawable.egg_step_1
            BoilPreset.SOFT -> R.drawable.egg_step_2
            BoilPreset.MEDIUM_SOFT -> R.drawable.egg_step_3
            BoilPreset.MEDIUM -> R.drawable.egg_step_4
            BoilPreset.MEDIUM_HARD -> R.drawable.egg_step_5
            BoilPreset.HARD_SOFT -> R.drawable.egg_step_6
            BoilPreset.HARD -> R.drawable.egg_step_7
            BoilPreset.OVERCOOKED -> R.drawable.egg_step_8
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

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        try {
            timerManager.resetTimer()
            notificationHelper.cancelNotification()
        } catch (_: Exception) {}
        stopSelf()
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceJob.cancel()
        mediaSession?.isActive = false
        mediaSession?.release()
        mediaPlayerRunning?.release()
        mediaPlayerDone?.release()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
