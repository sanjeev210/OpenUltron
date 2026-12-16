package com.sanjeev.openultron.android

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.sanjeev.openultron.android.service.VoiceForegroundService

class MainActivity : Activity() {
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        status = TextView(this).apply {
            text = "Ultron Android\nVoice foundation — Phase 1"
            textSize = 20f
            gravity = Gravity.CENTER
        }
        val startButton = Button(this).apply {
            text = "Start microphone service"
            setOnClickListener { requestPermissionsAndStart() }
        }
        val stopButton = Button(this).apply {
            text = "Stop microphone service"
            setOnClickListener {
                stopService(Intent(this@MainActivity, VoiceForegroundService::class.java))
                status.text = "Ultron Android\nMicrophone service stopped"
            }
        }
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(32, 32, 32, 32)
            addView(status)
            addView(startButton)
            addView(stopButton)
        })
    }

    private fun requestPermissionsAndStart() {
        val required = buildList {
            add(Manifest.permission.RECORD_AUDIO)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        val missing = required.filter {
            checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) {
            requestPermissions(missing.toTypedArray(), REQUEST_AUDIO_PERMISSIONS)
        } else startVoiceService()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != REQUEST_AUDIO_PERMISSIONS) return
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            startVoiceService()
        } else {
            Toast.makeText(this, "Microphone permission is required.", Toast.LENGTH_LONG).show()
        }
    }

    private fun startVoiceService() {
        val intent = Intent(this, VoiceForegroundService::class.java)
            .setAction(VoiceForegroundService.ACTION_START)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(intent)
        else startService(intent)
        status.text = "Ultron Android\nMicrophone service running"
    }

    private companion object {
        const val REQUEST_AUDIO_PERMISSIONS = 1001
    }
}
