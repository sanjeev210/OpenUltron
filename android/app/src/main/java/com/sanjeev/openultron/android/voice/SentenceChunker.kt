package com.sanjeev.openultron.android.voice
/** Emits complete sentence-sized chunks and retains an unfinished tail. */
class SentenceChunker {
    private val pending = StringBuilder()
    fun append(delta: String): List<String> {
        pending.append(delta)
        val ready = mutableListOf<String>()
        while (true) {
            val boundary = findBoundary(pending) ?: break
            val chunk = pending.substring(0, boundary).trim()
            pending.delete(0, boundary)
            if (chunk.isNotEmpty()) ready += chunk
        }
        return ready
    }
    fun finish(): String? {
        val tail = pending.toString().trim()
        pending.clear()
        return tail.takeIf { it.isNotEmpty() }
    }
    private fun findBoundary(text: CharSequence): Int? {
        for (index in text.indices) {
            if (text[index] in charArrayOf('.', '!', '?', '\n') &&
                (index + 1 == text.length || text[index + 1].isWhitespace())) return index + 1
        }
        return null
    }
}
