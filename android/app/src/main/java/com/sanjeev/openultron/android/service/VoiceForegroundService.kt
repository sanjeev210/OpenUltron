package com.sanjeev.openultron.android.service
import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import com.sanjeev.openultron.android.config.ProviderConfigStore
import com.sanjeev.openultron.android.voice.SentenceChunker
import com.sanjeev.openultron.android.voice.stages.AndroidSpeechRecognizer
import com.sanjeev.openultron.android.voice.stages.AndroidTextToSpeech
import com.sanjeev.openultron.android.voice.stages.ChatMessage
import com.sanjeev.openultron.android.voice.stages.OkHttpStreamingLlm
import com.sanjeev.openultron.android.voice.stages.SttEvent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

/** Owns the Android speech -> streaming LLM -> sentence TTS conversation loop. */
class VoiceForegroundService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var listenJob: Job? = null
    private var speechOutput: AndroidTextToSpeech? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        speechOutput = AndroidTextToSpeech(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopAssistant()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf(startId)
                return START_NOT_STICKY
            }
            else -> {
                if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                    Log.w(TAG, "Microphone permission missing; stopping service")
                    stopSelf(startId)
                    return START_NOT_STICKY
                }
                startAsForeground()
                startAssistant()
                return START_NOT_STICKY
            }
        }
    }

    private fun startAssistant() {
        if (listenJob?.isActive == true) return
        val config = ProviderConfigStore(this).load()
        if (config == null || config.apiKey.isBlank()) {
            Log.w(TAG, "No provider API key configured. Configure a key before starting Ultron.")
            return
        }
        val stt = AndroidSpeechRecognizer(this)
        val llm = OkHttpStreamingLlm(config)
        val tts = speechOutput ?: return
        listenJob = serviceScope.launch {
            stt.listen().catch { error -> Log.e(TAG, "Speech recognition stream failed", error) }
                .collect { event ->
                    when (event) {
                        is SttEvent.Partial -> Log.d(TAG, "STT partial received")
                        is SttEvent.Failure -> Log.w(TAG, event.message)
                        is SttEvent.Final -> {
                            val prompt = event.text.trim()
                            if (prompt.isNotEmpty()) {
                                Log.i(TAG, "STT final received (" + prompt.length + " chars)")
                                respond(prompt, llm, tts)
                            }
                        }
                    }
                }
        }
    }

    private suspend fun respond(prompt: String, llm: OkHttpStreamingLlm, tts: AndroidTextToSpeech) {
        val startedAt = System.nanoTime()
        val chunker = SentenceChunker()
        try {
            llm.stream(listOf(
                ChatMessage("system", "You are Ultron, a concise and helpful voice assistant. Reply naturally and briefly."),
                ChatMessage("user", prompt)
            )).collect { delta ->
                chunker.append(delta).forEach { sentence ->
                    tts.speakChunk(sentence)
                    Log.d(TAG, "Spoken chunk elapsed ms: " + ((System.nanoTime() - startedAt) / 1_000_000))
                }
            }
            chunker.finish()?.let { tts.speakChunk(it) }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Log.e(TAG, "Assistant response failed", error)
        }
    }

    private fun stopAssistant() {
        listenJob?.cancel()
        listenJob = null
        serviceScope.launch { speechOutput?.stop() }
    }

    override fun onDestroy() {
        stopAssistant()
        speechOutput?.let { output -> serviceScope.launch { output.shutdown() } }
        serviceScope.cancel()
        super.onDestroy()
    }
    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "Ultron voice assistant", NotificationManager.IMPORTANCE_LOW)
                .apply { description = "Shown while Ultron is using the microphone" }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }
    private fun startAsForeground() {
        val notification = Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("Ultron is listening")
            .setContentText("Voice assistant is active").setOngoing(true).build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        } else startForeground(NOTIFICATION_ID, notification)
    }
    companion object {
        const val ACTION_START = "com.sanjeev.openultron.android.action.START"
        const val ACTION_STOP = "com.sanjeev.openultron.android.action.STOP"
        private const val TAG = "UltronVoiceService"
        private const val CHANNEL_ID = "ultron_voice"
        private const val NOTIFICATION_ID = 2101
    }
}
