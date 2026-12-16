package com.sanjeev.openultron.android.audio

import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Process
import android.util.Log

/** Low-buffer mono PCM16 microphone capture. */
class AudioCapture {
    @Volatile private var running = false
    private var recorder: AudioRecord? = null
    private var worker: Thread? = null

    @Synchronized
    fun start(onFrame: (ShortArray) -> Unit) {
        check(!running) { "Audio capture is already running" }
        val minimum = AudioRecord.getMinBufferSize(
            AudioCaptureConfig.SAMPLE_RATE_HZ,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        check(minimum > 0) { "Device does not support the requested microphone format" }
        val audioRecord = AudioRecord(
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            AudioCaptureConfig.SAMPLE_RATE_HZ,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            AudioCaptureConfig.bufferSizeBytes(minimum)
        )
        check(audioRecord.state == AudioRecord.STATE_INITIALIZED) {
            audioRecord.release()
            "Unable to initialize AudioRecord"
        }
        recorder = audioRecord
        running = true
        try {
            audioRecord.startRecording()
        } catch (error: Exception) {
            running = false
            recorder = null
            audioRecord.release()
            throw error
        }
        worker = Thread({
            Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
            val frame = ShortArray(AudioCaptureConfig.FRAME_SAMPLES)
            while (running) {
                val count = audioRecord.read(frame, 0, frame.size, AudioRecord.READ_BLOCKING)
                if (count > 0) {
                    try {
                        onFrame(frame.copyOf(count))
                    } catch (error: Exception) {
                        Log.e(TAG, "Audio frame consumer failed", error)
                    }
                } else if (count < 0 && running) {
                    Log.e(TAG, "AudioRecord read failed with code $count")
                    running = false
                }
            }
        }, "Ultron-AudioCapture").also { it.start() }
    }

    @Synchronized
    fun stop() {
        running = false
        val activeRecorder = recorder
        try {
            if (activeRecorder?.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                activeRecorder.stop()
            }
        } catch (error: IllegalStateException) {
            Log.w(TAG, "AudioRecord was already stopped", error)
        }
        worker?.join(STOP_JOIN_TIMEOUT_MS)
        worker = null
        activeRecorder?.release()
        recorder = null
    }

    private companion object {
        const val TAG = "UltronAudioCapture"
        const val STOP_JOIN_TIMEOUT_MS = 500L
    }
}
