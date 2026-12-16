package com.sanjeev.openultron.android.voice.stages

import kotlinx.coroutines.flow.Flow

/** Swappable stage contracts. Implementations arrive in their assigned phases. */
interface WakeWord {
    fun process(pcm16Frame: ShortArray): Boolean
    fun reset()
}

data class VadEvent(
    val speechStarted: Boolean = false,
    val speechEnded: Boolean = false
)

interface Vad {
    fun process(pcm16Frame: ShortArray): VadEvent
    fun reset()
}

sealed interface SttEvent {
    data class Partial(val text: String) : SttEvent
    data class Final(val text: String) : SttEvent
    data class Failure(val message: String) : SttEvent
}

interface Stt {
    fun transcribe(audioFrames: Flow<ShortArray>): Flow<SttEvent>
}

data class ChatMessage(val role: String, val content: String)

interface Llm {
    fun stream(messages: List<ChatMessage>): Flow<String>
}

interface Tts {
    suspend fun speakChunk(text: String)
    suspend fun stop()
}
