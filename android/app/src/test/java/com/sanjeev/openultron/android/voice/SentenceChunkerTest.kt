package com.sanjeev.openultron.android.voice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
class SentenceChunkerTest {
    @Test fun emitsCompleteSentencesAndKeepsTail() {
        val chunker = SentenceChunker()
        assertEquals(listOf("Hello."), chunker.append("Hello. How are"))
        assertEquals(listOf("you?"), chunker.append(" you?"))
        assertEquals("Goodbye", chunker.finish())
    }
    @Test fun finishReturnsNullWhenBufferIsEmpty() {
        assertNull(SentenceChunker().finish())
    }
}
