package com.sanjeev.openultron.android.voice.stages
import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID
class AndroidTextToSpeech(context: Context) : Tts {
    private val engineReady = CompletableDeferred<TextToSpeech>()
    private lateinit var engine: TextToSpeech
    init {
        engine = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                engine.setLanguage(Locale.US); engine.setSpeechRate(1.0f)
                engineReady.complete(engine)
            } else engineReady.completeExceptionally(
                IllegalStateException("Android TTS initialization failed: " + status)
            )
        }
    }
    override suspend fun speakChunk(text: String) {
        if (text.isBlank()) return
        val tts = engineReady.await()
        val completed = CompletableDeferred<Unit>()
        val id = UUID.randomUUID().toString()
        withContext(Dispatchers.Main.immediate) {
            tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) = Unit
                override fun onDone(utteranceId: String?) { if (utteranceId == id) completed.complete(Unit) }
                @Deprecated("Deprecated by Android")
                override fun onError(utteranceId: String?) {
                    if (utteranceId == id) completed.completeExceptionally(IllegalStateException("Android TTS failed"))
                }
                override fun onError(utteranceId: String?, errorCode: Int) {
                    if (utteranceId == id) completed.completeExceptionally(
                        IllegalStateException("Android TTS error: " + errorCode)
                    )
                }
            })
            if (tts.speak(text, TextToSpeech.QUEUE_ADD, null, id) == TextToSpeech.ERROR) {
                completed.completeExceptionally(IllegalStateException("Android TTS rejected the text chunk"))
            }
        }
        completed.await()
    }
    override suspend fun stop() {
        withContext(Dispatchers.Main.immediate) { if (engineReady.isCompleted) engine.stop() }
    }
    suspend fun shutdown() { withContext(Dispatchers.Main.immediate) { engine.shutdown() } }
}
