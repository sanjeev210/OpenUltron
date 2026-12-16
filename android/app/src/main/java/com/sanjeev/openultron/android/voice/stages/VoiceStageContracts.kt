package com.sanjeev.openultron.android.voice.stages
import kotlinx.coroutines.flow.Flow
interface WakeWord {
    fun process(pcm16Frame: ShortArray): Boolean
    fun reset()
}
data class VadEvent(val speechStarted: Boolean = false, val speechEnded: Boolean = false)
interface Vad {
    fun process(pcm16Frame: ShortArray): VadEvent
    fun reset()
}
sealed interface SttEvent {
    data class Partial(val text: String) : SttEvent
    data class Final(val text: String) : SttEvent
    data class Failure(val message: String) : SttEvent
}
/** Platform recognizers may own microphone capture; PCM-based engines can share this event contract. */
interface Stt { fun listen(): Flow<SttEvent> }
data class ChatMessage(val role: String, val content: String)
interface Llm { fun stream(messages: List<ChatMessage>): Flow<String> }
interface Tts {
    suspend fun speakChunk(text: String)
    suspend fun stop()
}
