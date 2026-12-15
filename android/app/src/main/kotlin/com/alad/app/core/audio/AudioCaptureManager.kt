package com.alad.app.core.audio

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioPlaybackCaptureConfiguration
import android.media.AudioRecord
import android.media.projection.MediaProjection
import android.util.Log

class AudioCaptureManager {
    private var audioRecord: AudioRecord? = null
    private var captureThread: Thread? = null
    @Volatile private var isRecording = false

    companion object {
        private const val TAG = "AudioCaptureManager"
        const val SAMPLE_RATE = 16000
        const val CHANNEL_CONFIG = AudioFormat.CHANNEL_IN_MONO
        const val AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT
        val MIN_BUFFER_SIZE = AudioRecord.getMinBufferSize(SAMPLE_RATE, CHANNEL_CONFIG, AUDIO_FORMAT)
        const val CHUNK_SIZE = 320 // 10ms of 16kHz, 16-bit mono PCM (best-effort; actual read sizes may vary)
    }

    @SuppressLint("MissingPermission")
    fun startCapture(
        mediaProjection: MediaProjection,
        appUid: Int,
        targetAppUid: Int = 0,
        onAudioData: (ByteArray) -> Unit,
        onCaptureError: (Throwable) -> Unit = {}
    ) {
        if (isRecording) return

        try {
            val configBuilder = AudioPlaybackCaptureConfiguration.Builder(mediaProjection)
            if (targetAppUid > 0) {
                // addMatchingUid is mutually exclusive with excludeUid in Android's API.
                // The picker never offers this app itself, so no self-exclusion is needed here.
                require(targetAppUid != appUid) { "The selected source app shares this app's UID" }
                configBuilder.addMatchingUid(targetAppUid)
            } else {
                configBuilder.addMatchingUsage(AudioAttributes.USAGE_MEDIA)
                    .addMatchingUsage(AudioAttributes.USAGE_GAME)
                    .addMatchingUsage(AudioAttributes.USAGE_UNKNOWN)
                if (appUid > 0) configBuilder.excludeUid(appUid)
            }
                
            val config = configBuilder.build()

            val format = AudioFormat.Builder()
                .setEncoding(AUDIO_FORMAT)
                .setSampleRate(SAMPLE_RATE)
                .setChannelMask(CHANNEL_CONFIG)
                .build()

            val bufferSize = maxOf(MIN_BUFFER_SIZE, CHUNK_SIZE * 4)

            audioRecord = AudioRecord.Builder()
                .setAudioFormat(format)
                .setAudioPlaybackCaptureConfig(config)
                .setBufferSizeInBytes(bufferSize)
                .build()

            if (audioRecord?.state != AudioRecord.STATE_INITIALIZED) {
                Log.e(TAG, "AudioRecord failed to initialize! State: ${audioRecord?.state}")
                audioRecord?.release()
                audioRecord = null
                throw IllegalStateException("AudioRecord failed to initialize")
            }

            audioRecord?.startRecording()
            isRecording = true
            Log.d(TAG, "AudioPlaybackCapture started successfully. Recording state: ${audioRecord?.recordingState}")
            
            captureThread = Thread({
                android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_URGENT_AUDIO)
                val buffer = ByteArray(CHUNK_SIZE)
                var chunksRead = 0
                while (isRecording) {
                    val read = audioRecord?.read(buffer, 0, buffer.size) ?: 0
                    if (read > 0 && isRecording) {
                        chunksRead++
                        if (chunksRead % 100 == 0) {
                            Log.d(TAG, "Captured 100 audio chunks; last chunk size=$read bytes")
                        }
                        onAudioData(buffer.copyOf(read))
                    } else if (read < 0 && isRecording) {
                        val error = IllegalStateException("AudioRecord read error: $read")
                        Log.w(TAG, error.message ?: "AudioRecord read error")
                        isRecording = false
                        onCaptureError(error)
                        break
                    }
                }
            }, "AudioCaptureThread").also { it.start() }
        } catch (e: Exception) {
            Log.e(TAG, "Error starting capture", e)
            isRecording = false
            try { audioRecord?.release() } catch (_: Exception) { }
            audioRecord = null
            throw IllegalStateException("Unable to start Android playback capture", e)
        }
    }

    fun stopCapture() {
        isRecording = false
        try {
            audioRecord?.stop()
        } catch (e: Exception) {
            Log.w(TAG, "Error stopping audioRecord", e)
        }
        try {
            captureThread?.join(300)
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
        }
        try {
            audioRecord?.release()
        } catch (e: Exception) {
            Log.w(TAG, "Error releasing audioRecord", e)
        }
        captureThread = null
        audioRecord = null
    }
}
