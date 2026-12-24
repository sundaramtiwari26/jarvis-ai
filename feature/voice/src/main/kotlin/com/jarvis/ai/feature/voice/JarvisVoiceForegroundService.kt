package com.jarvis.ai.feature.voice

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.jarvis.ai.core.model.AssistantLanguage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Transparent, user-controlled Foreground Service for wake-word detection ("Hey Jarvis").
 *
 * Always displays a persistent Android microphone notification with a Stop button while active,
 * requires RECORD_AUDIO + FOREGROUND_SERVICE_MICROPHONE, and automatically falls back to
 * stopped state if SpeechRecognizer is unavailable on the device.
 */
class JarvisVoiceForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var recognitionEngine: AndroidSpeechRecognizerEngine? = null
    private var listenerJob: Job? = null
    private var currentLanguage: AssistantLanguage = AssistantLanguage.ENGLISH
    private var active = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopServiceCleanly("Wake-word listener stopped.")
            return START_NOT_STICKY
        }

        val hasAudioPermission = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasAudioPermission) {
            stopServiceCleanly("RECORD_AUDIO permission missing; foreground wake-word cannot start.")
            return START_NOT_STICKY
        }

        val languageName = intent?.getStringExtra(EXTRA_LANGUAGE)
        currentLanguage = AssistantLanguage.entries.firstOrNull { it.name == languageName }
            ?: AssistantLanguage.ENGLISH

        ensureNotificationChannel()
        val notification = buildNotification()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        val engine = recognitionEngine ?: AndroidSpeechRecognizerEngine(this).also {
            recognitionEngine = it
        }

        if (!engine.isRecognitionAvailable()) {
            stopServiceCleanly("SpeechRecognizer service unavailable on device; use manual mic or text.")
            return START_NOT_STICKY
        }

        if (!active) {
            active = true
            WakeWordServiceBus.setRunning(true, "Listening in foreground for 'Hey Jarvis'...")
            startWakeLoop(engine)
        }

        return START_STICKY
    }

    private fun startWakeLoop(engine: AndroidSpeechRecognizerEngine) {
        listenerJob?.cancel()
        listenerJob = serviceScope.launch {
            launch {
                engine.events.collect { event ->
                    if (!active) return@collect
                    when (event) {
                        is SpeechRecognitionEvent.FinalResult -> {
                            val match = WakeWordMatcher.match(event.text)
                            if (match.detected) {
                                WakeWordServiceBus.emitWakeCommand(match.trailingCommand)
                            }
                            delay(450)
                            if (active) engine.startListening(currentLanguage)
                        }
                        is SpeechRecognitionEvent.Error -> {
                            val backoffMs = if (event.isNoMatchOrTimeout) 350L else 1500L
                            delay(backoffMs)
                            if (active) engine.startListening(currentLanguage)
                        }
                        else -> Unit
                    }
                }
            }
            engine.startListening(currentLanguage)
        }
    }

    private fun stopServiceCleanly(reason: String) {
        active = false
        listenerJob?.cancel()
        listenerJob = null
        recognitionEngine?.destroy()
        recognitionEngine = null
        WakeWordServiceBus.setRunning(false, reason)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        active = false
        listenerJob?.cancel()
        recognitionEngine?.destroy()
        recognitionEngine = null
        WakeWordServiceBus.setRunning(false)
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun ensureNotificationChannel() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val existing = manager.getNotificationChannel(CHANNEL_ID)
        if (existing == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "JARVIS Voice Listener",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Active indicator when JARVIS hands-free wake-word listening is enabled"
                setShowBadge(false)
            }
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val stopIntent = Intent(this, JarvisVoiceForegroundService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            101,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
        val launchPendingIntent = launchIntent?.let {
            PendingIntent.getActivity(
                this,
                102,
                it,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("JARVIS Voice Listener Active")
            .setContentText("Listening for \"Hey Jarvis\" (${currentLanguage.displayName})")
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .apply {
                if (launchPendingIntent != null) {
                    setContentIntent(launchPendingIntent)
                }
            }
            .addAction(
                android.R.drawable.ic_media_pause,
                "Stop",
                stopPendingIntent
            )
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "jarvis_voice_listener"
        private const val NOTIFICATION_ID = 2001
        private const val ACTION_STOP = "com.jarvis.ai.feature.voice.ACTION_STOP"
        private const val EXTRA_LANGUAGE = "extra_language"

        fun start(context: Context, language: AssistantLanguage) {
            val intent = Intent(context, JarvisVoiceForegroundService::class.java).apply {
                putExtra(EXTRA_LANGUAGE, language.name)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, JarvisVoiceForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
