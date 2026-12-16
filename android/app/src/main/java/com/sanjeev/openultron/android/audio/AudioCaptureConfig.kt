package com.sanjeev.openultron.android.audio

/** Shared PCM capture settings: 20 ms at 16 kHz is 320 mono PCM16 samples. */
object AudioCaptureConfig {
    const val SAMPLE_RATE_HZ = 16_000
    const val CHANNEL_COUNT = 1
    const val FRAME_DURATION_MS = 20
    const val BYTES_PER_SAMPLE = 2
    const val FRAME_SAMPLES = SAMPLE_RATE_HZ * FRAME_DURATION_MS / 1_000
    const val FRAME_BYTES = FRAME_SAMPLES * BYTES_PER_SAMPLE
    const val MIN_BUFFER_FRAMES = 4

    fun bufferSizeBytes(platformMinimumBytes: Int): Int {
        val requested = maxOf(platformMinimumBytes, FRAME_BYTES * MIN_BUFFER_FRAMES)
        val remainder = requested % FRAME_BYTES
        return if (remainder == 0) requested else requested + FRAME_BYTES - remainder
    }
}
