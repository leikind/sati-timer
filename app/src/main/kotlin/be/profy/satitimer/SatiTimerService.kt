package be.profy.satitimer

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import be.profy.satitimer.core.Finished
import be.profy.satitimer.core.MS_PER_SECOND
import be.profy.satitimer.core.Meditating
import be.profy.satitimer.core.PREPARATION_SECONDS
import be.profy.satitimer.core.Preparing
import be.profy.satitimer.core.SessionPosition
import be.profy.satitimer.core.TimerClock
import be.profy.satitimer.core.sessionPosition
import be.profy.satitimer.data.MeditationRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val DEFAULT_DURATION_SECONDS = 1200

data class TimerServiceState(
    val timerState: TimerState = TimerState.STOPPED,
    val remainingTime: Int = DEFAULT_DURATION_SECONDS,
    val preparationTime: Int = PREPARATION_SECONDS,
    val totalTime: Int = DEFAULT_DURATION_SECONDS,
)

class SatiTimerService : Service() {
    companion object {
        const val NOTIFICATION_CHANNEL_ID = "sati_timer_channel"
        const val NOTIFICATION_ID = 1

        const val ACTION_START_TIMER = "START_TIMER"
        const val ACTION_STOP_TIMER = "STOP_TIMER"
        const val ACTION_PAUSE_TIMER = "PAUSE_TIMER"
        const val ACTION_RESUME_TIMER = "RESUME_TIMER"

        const val EXTRA_DURATION = "duration"

        // Intent actions for broadcasts
        const val ACTION_TIMER_UPDATE = "com.example.satitimer.TIMER_UPDATE"
        const val EXTRA_TIMER_STATE = "timer_state"
        const val EXTRA_REMAINING_TIME = "remaining_time"
        const val EXTRA_PREPARATION_TIME = "preparation_time"
        const val EXTRA_TOTAL_TIME = "total_time"

        private const val WAKE_LOCK_MARGIN_MS = 5_000L
        private const val TICK_MS = 100L
        private const val GONG_MS = 2_000L
    }

    private val binder = LocalBinder()
    private var mediaPlayer: MediaPlayer? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private lateinit var meditationRepository: MeditationRepository
    private var audioManager: AudioManager? = null
    private var audioFocusRequest: AudioFocusRequest? = null

    private val serviceScope = CoroutineScope(Dispatchers.Main + Job())
    private var timerJob: Job? = null
    private var clock = TimerClock(startedAt = 0)

    // Current timer state using StateFlow
    private val _state = MutableStateFlow(TimerServiceState())
    val state: StateFlow<TimerServiceState> = _state.asStateFlow()

    // Convenience properties
    private var currentState: TimerState
        get() = _state.value.timerState
        set(value) {
            _state.value = _state.value.copy(timerState = value)
        }

    inner class LocalBinder : Binder() {
        fun getService(): SatiTimerService = this@SatiTimerService
    }

    override fun onCreate() {
        super.onCreate()
        android.util.Log.d("SatiTimer", "Service onCreate() called")
        meditationRepository = MeditationRepository(this)
        createNotificationChannel()
        initializeMediaPlayer()
        setupAudioManager()
        acquireWakeLock()
    }

    override fun onBind(intent: Intent): IBinder = binder

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        android.util.Log.d(
            "SatiTimer",
            "Service onStartCommand called with action: ${intent?.action}, flags: $flags, startId: $startId",
        )
        when (intent?.action) {
            ACTION_START_TIMER -> {
                val duration = intent.getIntExtra(EXTRA_DURATION, DEFAULT_DURATION_SECONDS)
                android.util.Log.d("SatiTimer", "Starting timer for $duration seconds")
                startTimer(duration)
            }

            ACTION_STOP_TIMER -> {
                android.util.Log.d("SatiTimer", "Stopping timer")
                stopTimer()
            }

            ACTION_PAUSE_TIMER -> {
                pauseTimer()
            }

            ACTION_RESUME_TIMER -> {
                resumeTimer()
            }
        }
        android.util.Log.d("SatiTimer", "Service onStartCommand returning START_STICKY")
        return START_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        android.util.Log.d(
            "SatiTimer",
            "Service onTaskRemoved called - app was removed from recent apps",
        )
        super.onTaskRemoved(rootIntent)
    }

    override fun onLowMemory() {
        android.util.Log.w("SatiTimer", "Service onLowMemory called - system is low on memory")
        super.onLowMemory()
    }

    override fun onTrimMemory(level: Int) {
        android.util.Log.w("SatiTimer", "Service onTrimMemory called with level: $level")
        super.onTrimMemory(level)
    }

    private fun createNotificationChannel() {
        android.util.Log.d("SatiTimer", "Creating notification channel")
        val channel =
            NotificationChannel(
                NOTIFICATION_CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = getString(R.string.notification_channel_description)
                setSound(null, null)
            }

        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.createNotificationChannel(channel)
        android.util.Log.d("SatiTimer", "Notification channel created successfully")
    }

    private fun initializeMediaPlayer() {
        try {
            mediaPlayer = MediaPlayer.create(this, R.raw.gong)
        } catch (e: Exception) {
            android.util.Log.e("SatiTimer", "Failed to load the gong", e)
        }
    }

    private fun acquireWakeLock() {
        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "SatiTimer:TimerWakeLock")
        wakeLock?.setReferenceCounted(false)
    }

    private fun setupAudioManager() {
        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioFocusRequest =
                AudioFocusRequest
                    .Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(
                        AudioAttributes
                            .Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build(),
                    ).setAcceptsDelayedFocusGain(true)
                    .setOnAudioFocusChangeListener { focusChange ->
                        android.util.Log.d("SatiTimer", "Audio focus changed: $focusChange")
                        // We don't need to handle focus changes - we just want to take focus
                        // to pause other apps during meditation
                    }.build()
        }
    }

    private fun requestAudioFocus(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioFocusRequest?.let { request ->
                val result = audioManager?.requestAudioFocus(request)
                result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            }
                ?: false
        } else {
            @Suppress("DEPRECATION")
            val result =
                audioManager?.requestAudioFocus(
                    { focusChange ->
                        android.util.Log.d("SatiTimer", "Audio focus changed: $focusChange")
                    },
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN,
                )
            result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        }

    private fun releaseAudioFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioFocusRequest?.let { request -> audioManager?.abandonAudioFocusRequest(request) }
        } else {
            @Suppress("DEPRECATION")
            audioManager?.abandonAudioFocus { focusChange ->
                android.util.Log.d("SatiTimer", "Audio focus abandoned: $focusChange")
            }
        }
    }

    fun startTimer(durationSeconds: Int) {
        android.util.Log.d("SatiTimer", "startTimer called with duration: $durationSeconds")
        _state.value =
            TimerServiceState(
                timerState = TimerState.PREPARING,
                totalTime = durationSeconds,
                remainingTime = durationSeconds,
                preparationTime = PREPARATION_SECONDS,
            )
        clock = TimerClock(startedAt = SystemClock.elapsedRealtime())
        holdWakeLock()

        // Request audio focus to pause other apps
        val audioFocusGranted = requestAudioFocus()
        android.util.Log.d("SatiTimer", "Audio focus granted: $audioFocusGranted")

        val notification = createNotification()
        android.util.Log.d("SatiTimer", "About to start foreground service with notification")
        try {
            startForeground(NOTIFICATION_ID, notification)
            android.util.Log.d("SatiTimer", "Foreground service started successfully")

            // Verify the notification is visible
            val notificationManager =
                getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val activeNotifications = notificationManager.activeNotifications
            android.util.Log.d("SatiTimer", "Active notifications count: ${activeNotifications.size}")
            activeNotifications.forEach { notification ->
                android.util.Log.d(
                    "SatiTimer",
                    "Active notification ID: ${notification.id}, tag: ${notification.tag}",
                )
            }
        } catch (e: Exception) {
            android.util.Log.e("SatiTimer", "Failed to start foreground service", e)
        }
        startTimerCountdown()
    }

    fun stopTimer() {
        timerJob?.cancel()
        _state.value =
            _state.value.copy(
                timerState = TimerState.STOPPED,
                remainingTime = _state.value.totalTime,
                preparationTime = PREPARATION_SECONDS,
            )

        wakeLock?.release()
        releaseAudioFocus()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    fun pauseTimer() {
        android.util.Log.d("SatiTimer", "pauseTimer called, current state: $currentState")
        // While the final gong plays, the session is over but not saved yet.
        if (currentState == TimerState.RUNNING && position() != Finished) {
            timerJob?.cancel()
            clock = clock.pause(SystemClock.elapsedRealtime())
            wakeLock?.release()
            _state.value = _state.value.copy(timerState = TimerState.PAUSED)
            updateNotification()
            android.util.Log.d("SatiTimer", "Timer paused and notification updated")
        }
    }

    fun resumeTimer() {
        android.util.Log.d("SatiTimer", "resumeTimer called, current state: $currentState")
        if (currentState == TimerState.PAUSED) {
            clock = clock.resume(SystemClock.elapsedRealtime())
            holdWakeLock()
            _state.value = _state.value.copy(timerState = TimerState.RUNNING)
            startTimerCountdown()
            updateNotification()
            android.util.Log.d("SatiTimer", "Timer resumed and notification updated")
        }
    }

    private fun holdWakeLock() {
        val elapsedMs = clock.elapsed(SystemClock.elapsedRealtime())
        val sessionMs = (PREPARATION_SECONDS + _state.value.totalTime) * MS_PER_SECOND
        wakeLock?.acquire(sessionMs - elapsedMs + WAKE_LOCK_MARGIN_MS)
    }

    private fun position(): SessionPosition =
        sessionPosition(
            preparationMs = PREPARATION_SECONDS * MS_PER_SECOND,
            meditationMs = _state.value.totalTime * MS_PER_SECOND,
            elapsedMs = clock.elapsed(SystemClock.elapsedRealtime()),
        )

    private fun startTimerCountdown() {
        android.util.Log.d("SatiTimer", "startTimerCountdown called")
        timerJob =
            serviceScope.launch {
                while (true) {
                    when (val position = position()) {
                        is Preparing -> {
                            show(_state.value.copy(preparationTime = position.secondsLeft))
                        }

                        is Meditating -> {
                            if (currentState == TimerState.PREPARING) playGong()
                            show(
                                _state.value.copy(
                                    timerState = TimerState.RUNNING,
                                    remainingTime = position.secondsLeft,
                                ),
                            )
                        }

                        Finished -> {
                            finishSession()
                            break
                        }
                    }
                    delay(TICK_MS)
                }
            }
    }

    private fun show(state: TimerServiceState) {
        // Android drops notification updates above about 5 per second, also the one for a pause.
        if (state == _state.value) return
        _state.value = state
        updateNotification()
    }

    private suspend fun finishSession() {
        android.util.Log.d("SatiTimerService", "Timer finished, playing gong")
        playGong()
        delay(GONG_MS)

        val actualDuration = _state.value.totalTime
        android.util.Log.d(
            "SatiTimerService",
            "Completing session with duration: $actualDuration seconds",
        )
        CoroutineScope(Dispatchers.IO).launch { meditationRepository.completeSession(actualDuration) }

        stopTimer()
    }

    private fun playGong() {
        try {
            mediaPlayer?.let { player ->
                if (player.isPlaying) {
                    player.stop()
                    player.prepare()
                }
                player.start()
            }
        } catch (e: Exception) {
            android.util.Log.e("SatiTimer", "Failed to play the gong", e)
        }
    }

    private fun createNotification(): Notification {
        val state = _state.value
        android.util.Log.d(
            "SatiTimer",
            "Creating notification for state: ${state.timerState}, " +
                "remaining: ${state.remainingTime}, prep: ${state.preparationTime}",
        )

        val notificationIntent = Intent(this, MainActivity::class.java)
        val pendingIntent =
            PendingIntent.getActivity(
                this,
                0,
                notificationIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

        val contentText =
            when (state.timerState) {
                TimerState.PREPARING -> {
                    getString(R.string.notification_preparing, state.preparationTime)
                }

                TimerState.RUNNING -> {
                    getString(R.string.notification_meditating, formatTime(state.remainingTime))
                }

                TimerState.PAUSED -> {
                    getString(R.string.notification_paused, formatTime(state.remainingTime))
                }

                TimerState.STOPPED -> {
                    getString(R.string.notification_complete)
                }
            }

        android.util.Log.d("SatiTimer", "Notification content text: $contentText")

        val notification =
            NotificationCompat
                .Builder(this, NOTIFICATION_CHANNEL_ID)
                .setContentTitle(getString(R.string.meditation_timer))
                .setContentText(contentText)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentIntent(pendingIntent)
                .apply {
                    when (state.timerState) {
                        TimerState.RUNNING -> {
                            addAction(
                                android.R.drawable.ic_media_pause,
                                getString(R.string.pause),
                                serviceIntent(ACTION_PAUSE_TIMER),
                            )
                        }

                        TimerState.PAUSED -> {
                            addAction(
                                android.R.drawable.ic_media_play,
                                getString(R.string.resume),
                                serviceIntent(ACTION_RESUME_TIMER),
                            )
                        }

                        else -> {}
                    }
                }.addAction(
                    android.R.drawable.ic_menu_close_clear_cancel,
                    getString(R.string.stop),
                    serviceIntent(ACTION_STOP_TIMER),
                ).setOngoing(true)
                .setSilent(true)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .build()

        android.util.Log.d("SatiTimer", "Notification created successfully")
        return notification
    }

    private fun serviceIntent(timerAction: String): PendingIntent =
        PendingIntent.getService(
            this,
            0,
            Intent(this, SatiTimerService::class.java).apply { action = timerAction },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun updateNotification() {
        android.util.Log.d("SatiTimer", "updateNotification called")
        try {
            val notificationManager =
                getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val notification = createNotification()
            notificationManager.notify(NOTIFICATION_ID, notification)
            android.util.Log.d("SatiTimer", "Notification updated successfully")
        } catch (e: Exception) {
            android.util.Log.e("SatiTimer", "Failed to update notification", e)
        }
    }

    override fun onDestroy() {
        android.util.Log.d("SatiTimer", "Service onDestroy() called")
        super.onDestroy()
        timerJob?.cancel()
        mediaPlayer?.release()
        wakeLock?.release()
        releaseAudioFocus()
        android.util.Log.d("SatiTimer", "Service destroyed completely")
    }
}
