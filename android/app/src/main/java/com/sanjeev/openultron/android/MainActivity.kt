package com.sanjeev.openultron.android
import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.sanjeev.openultron.android.config.ProviderConfigStore
import com.sanjeev.openultron.android.service.VoiceForegroundService
class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var endpoint: EditText
    private lateinit var model: EditText
    private lateinit var apiKey: EditText
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val config = ProviderConfigStore(this).load()
        status = TextView(this).apply {
            text = "Ultron Android\nStreaming voice assistant — Phase 2"
            textSize = 20f
            gravity = Gravity.CENTER
        }
        endpoint = EditText(this).apply {
            hint = "HTTPS provider endpoint"; setSingleLine(true)
            setText(config?.endpoint ?: ProviderConfigStore.DEFAULT_ENDPOINT)
        }
        model = EditText(this).apply {
            hint = "Model identifier"; setSingleLine(true)
            setText(config?.model ?: ProviderConfigStore.DEFAULT_MODEL)
        }
        apiKey = EditText(this).apply {
            hint = "Provider API key"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            setSingleLine(true)
        }
        val saveButton = Button(this).apply {
            text = "Save provider securely"
            setOnClickListener {
                try {
                    ProviderConfigStore(this@MainActivity).save(
                        endpoint.text.toString(), model.text.toString(), apiKey.text.toString()
                    )
                    apiKey.text.clear()
                    status.text = "Provider settings saved securely."
                    Toast.makeText(this@MainActivity, "API key encrypted on this device.", Toast.LENGTH_SHORT).show()
                } catch (error: Exception) { status.text = error.message ?: "Could not save provider settings." }
            }
        }
        val startButton = Button(this).apply {
            text = "Start Ultron"; setOnClickListener { requestPermissionsAndStart() }
        }
        val stopButton = Button(this).apply {
            text = "Stop Ultron"
            setOnClickListener {
                stopService(Intent(this@MainActivity, VoiceForegroundService::class.java))
                status.text = "Ultron stopped."
            }
        }
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            setPadding(24, 24, 24, 24)
            addView(status); addView(endpoint); addView(model); addView(apiKey)
            addView(saveButton); addView(startButton); addView(stopButton)
        })
    }
    private fun requestPermissionsAndStart() {
        val required = buildList {
            add(Manifest.permission.RECORD_AUDIO)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
        }
        val missing = required.filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isNotEmpty()) requestPermissions(missing.toTypedArray(), REQUEST_AUDIO_PERMISSIONS)
        else startVoiceService()
    }
    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != REQUEST_AUDIO_PERMISSIONS) return
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            startVoiceService()
        } else Toast.makeText(this, "Microphone permission is required.", Toast.LENGTH_LONG).show()
    }
    private fun startVoiceService() {
        val intent = Intent(this, VoiceForegroundService::class.java).setAction(VoiceForegroundService.ACTION_START)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(intent) else startService(intent)
        status.text = "Ultron voice service starting."
    }
    private companion object { const val REQUEST_AUDIO_PERMISSIONS = 1001 }
}
