package com.sanjeev.openultron.android.voice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SentenceChunkerTest {
    @Test
    fun emitsCompleteSentencesAndKeepsUnfinishedTail() {
        val chunker = SentenceChunker()

        assertEquals(listOf("Hello."), chunker.append("Hello. How are"))
        assertEquals(listOf("How are you?"), chunker.append(" you? Goodbye"))
        assertEquals("Goodbye", chunker.finish())
    }

    @Test
    fun finishReturnsNullWhenBufferIsEmpty() {
        assertNull(SentenceChunker().finish())
    }

    @Test
    fun appendsAcrossMultipleDeltasBeforeSentenceBoundary() {
        val chunker = SentenceChunker()

        assertEquals(emptyList<String>(), chunker.append("This is"))
        assertEquals(emptyList<String>(), chunker.append(" still"))
        assertEquals(listOf("This is still ready."), chunker.append(" ready."))
    }
}
