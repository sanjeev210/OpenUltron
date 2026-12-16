package com.sanjeev.openultron.android.voice.stages
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/** Android SpeechRecognizer adapter with partial/final results and on-device preference. */
class AndroidSpeechRecognizer(private val context: Context) : Stt {
    override fun listen(): Flow<SttEvent> = callbackFlow {
        val main = Handler(Looper.getMainLooper())
        var recognizer: SpeechRecognizer? = null
        var stopped = false
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        fun restart() {
            if (!stopped) try {
                recognizer?.startListening(intent)
            } catch (error: Exception) {
                trySend(SttEvent.Failure(error.message ?: "Could not restart speech recognition"))
            }
        }
        val listener = object : RecognitionListener {
            override fun onReadyForSpeech(params: android.os.Bundle?) = Unit
            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() = Unit
            override fun onEvent(eventType: Int, params: android.os.Bundle?) = Unit
            override fun onPartialResults(results: android.os.Bundle?) {
                val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                if (text.isNotBlank()) trySend(SttEvent.Partial(text))
            }
            override fun onResults(results: android.os.Bundle?) {
                val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                if (text.isNotBlank()) trySend(SttEvent.Final(text))
                main.postDelayed({ restart() }, RESTART_DELAY_MS)
            }
            override fun onError(error: Int) {
                if (error != SpeechRecognizer.ERROR_RECOGNIZER_BUSY && error != SpeechRecognizer.ERROR_CLIENT) {
                    trySend(SttEvent.Failure("Speech recognition error: " + error))
                }
                main.postDelayed({ restart() }, RESTART_DELAY_MS)
            }
        }
        main.post {
            try {
                recognizer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    SpeechRecognizer.isOnDeviceRecognitionAvailable(context)) {
                    SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
                } else SpeechRecognizer.createSpeechRecognizer(context)
                recognizer?.setRecognitionListener(listener)
                restart()
            } catch (error: Exception) {
                trySend(SttEvent.Failure(error.message ?: "Speech recognition unavailable"))
                close(error)
            }
        }
        awaitClose {
            stopped = true
            main.post { recognizer?.cancel(); recognizer?.destroy(); recognizer = null }
        }
    }
    companion object { private const val RESTART_DELAY_MS = 250L }
}
