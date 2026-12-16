package com.sanjeev.openultron.android.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioCaptureConfigTest {
    @Test
    fun twentyMillisecondFrameContains320MonoSamples() {
        assertEquals(320, AudioCaptureConfig.FRAME_SAMPLES)
        assertEquals(640, AudioCaptureConfig.FRAME_BYTES)
    }

    @Test
    fun bufferIsAtLeastFourFramesAndAligned() {
        val bufferBytes = AudioCaptureConfig.bufferSizeBytes(1)
        assertEquals(4 * AudioCaptureConfig.FRAME_BYTES, bufferBytes)
        assertEquals(0, bufferBytes % AudioCaptureConfig.FRAME_BYTES)
    }

    @Test
    fun largerPlatformMinimumIsPreservedAndAlignedUp() {
        val platformMinimum = 1_001
        val bufferBytes = AudioCaptureConfig.bufferSizeBytes(platformMinimum)
        assertTrue(bufferBytes >= platformMinimum)
        assertEquals(0, bufferBytes % AudioCaptureConfig.FRAME_BYTES)
    }
}
