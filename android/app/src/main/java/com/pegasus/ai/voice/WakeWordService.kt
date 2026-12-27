package com.pegasus.ai.voice

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.pegasus.ai.MainActivity
import com.pegasus.ai.R
import com.pegasus.ai.data.local.SettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

const val ACTION_WAKE_WORD = "com.pegasus.ai.action.WAKE_WORD"
const val EXTRA_WAKE_TEXT = "text"

/**
 * Battery-conscious wake-word listener. Runs as a microphone foreground service and
 * continuously restarts recognition after each phrase until the wake word is spoken.
 * Android restricts always-on audio capture; this service is only started explicitly
 * by the user from Voice settings and shows a persistent notification while active.
 */
class WakeWordService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private lateinit var voiceEngine: VoiceEngine
    private var listening = false
    private var wakePhrase = "hey pegasus"

    override fun onCreate() {
        super.onCreate()
        voiceEngine = VoiceEngine(this)
        createNotificationChannel()
        scope.launch {
            wakePhrase = SettingsStore(this@WakeWordService).settings.first().wakeWordPhrase
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_pegasus_logo)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(R.string.wake_word_service_text))
            .setContentIntent(PendingActivity.get(this))
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        startLoop()
        return START_STICKY
    }

    private fun startLoop() {
        if (listening) return
        listening = true
        voiceEngine.startListening("en-US", object : VoiceListener {
            override fun onPartial(text: String) = Unit

            override fun onResult(text: String) {
                listening = false
                if (text.lowercase().contains(wakePhrase.lowercase())) {
                    val intent = Intent(ACTION_WAKE_WORD).apply {
                        setPackage(packageName)
                        putExtra(EXTRA_WAKE_TEXT, text)
                    }
                    sendBroadcast(intent)
                    stopSelf()
                } else {
                    // Not the wake word — keep listening.
                    voiceEngine.startListening("en-US", this)
                    listening = true
                }
            }

            override fun onError(message: String) {
                listening = false
                if (message != "Recognition stopped") {
                    scope.launch(Dispatchers.Default) {
                        kotlinx.coroutines.delay(1500)
                        if (listening.not()) startLoop()
                    }
                }
            }
        })
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(CHANNEL_ID, getString(R.string.wake_word_service_channel), NotificationManager.IMPORTANCE_LOW)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    override fun onDestroy() {
        listening = false
        voiceEngine.shutdown()
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL_ID = "pegasus_wake_word"
        private const val NOTIFICATION_ID = 4101

        fun start(context: Context) {
            val intent = Intent(context, WakeWordService::class.java)
            if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(intent) else context.startService(intent)
        }

        fun stop(context: Context) = context.stopService(Intent(context, WakeWordService::class.java))
    }
}

/** Small helper to keep the pending intent construction in one place. */
private object PendingActivity {
    fun get(context: Context): PendingIntent = PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
}
