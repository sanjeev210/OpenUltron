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
import com.sanjeev.openultron.android.audio.AudioCapture

/** Owns microphone capture while the assistant is active. */
class VoiceForegroundService : Service() {
    private var audioCapture: AudioCapture? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopCapture()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf(startId)
                return START_NOT_STICKY
            }
            else -> {
                if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) !=
                    PackageManager.PERMISSION_GRANTED
                ) {
                    Log.w(TAG, "Microphone permission missing; stopping service")
                    stopSelf(startId)
                    return START_NOT_STICKY
                }
                startAsForeground()
                startCapture()
                return START_NOT_STICKY
            }
        }
    }

    private fun startAsForeground() {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun startCapture() {
        if (audioCapture != null) return
        try {
            audioCapture = AudioCapture().also { capture ->
                capture.start {
                    // P2/P3 will connect streaming STT, VAD and wake-word stages here.
                }
            }
        } catch (error: Exception) {
            Log.e(TAG, "Unable to start microphone capture", error)
            stopCapture()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun stopCapture() {
        audioCapture?.stop()
        audioCapture = null
    }

    override fun onDestroy() {
        stopCapture()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Ultron voice assistant",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shown while Ultron is using the microphone"
            }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }
        return builder
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("Ultron is listening")
            .setContentText("Microphone service is active")
            .setOngoing(true)
            .build()
    }

    companion object {
        const val ACTION_START = "com.sanjeev.openultron.android.action.START"
        const val ACTION_STOP = "com.sanjeev.openultron.android.action.STOP"
        private const val TAG = "UltronVoiceService"
        private const val CHANNEL_ID = "ultron_voice"
        private const val NOTIFICATION_ID = 2101
    }
}
