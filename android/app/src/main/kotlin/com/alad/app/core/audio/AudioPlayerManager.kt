package com.alad.app.core.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.launch

class AudioPlayerManager {
    private var audioTrack: AudioTrack? = null

    private val playerScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    // Keep only a short live window. If Gemini produces audio slower than playback,
    // discard the oldest queued chunks rather than speaking far behind the video.
    private val audioChannel = Channel<ByteArray>(
        capacity = 4,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    private var playbackJob: Job? = null

    companion object {
        private const val TAG = "AudioPlayerManager"
        private const val SAMPLE_RATE = 24000
        private const val CHANNEL_CONFIG = AudioFormat.CHANNEL_OUT_MONO
        private const val AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT
    }

    @Volatile private var currentVolume: Float = 1.0f
    @Volatile private var isDubbingMuted: Boolean = false
    @Volatile private var currentVoicePersona: String = "Kore"
    @Volatile private var currentPlaybackSpeed: Float = 1.0f

    fun setVoicePersona(persona: String) {
        currentVoicePersona = persona
        Log.d(TAG, "Active Gemini voice: $persona (PCM voice is selected by the Live API)")
    }

    fun setPlaybackSpeed(speed: Float) {
        currentPlaybackSpeed = speed.coerceIn(0.75f, 1.25f)
        try {
            audioTrack?.setPlaybackRate((SAMPLE_RATE * currentPlaybackSpeed).toInt())
        } catch (e: Exception) {
            Log.w(TAG, "Playback speed update failed", e)
        }
    }

    fun start() {
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANT)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
            
        // Do not request transient-may-duck focus: it would lower the source app's audio
        // independently of the user's setting. Android does not expose per-app volume here.

        val minBufferSize = AudioTrack.getMinBufferSize(SAMPLE_RATE, CHANNEL_CONFIG, AUDIO_FORMAT)
        val bufferSize = maxOf(minBufferSize, 2048)

        val audioFormat = AudioFormat.Builder()
            .setSampleRate(SAMPLE_RATE)
            .setChannelMask(CHANNEL_CONFIG)
            .setEncoding(AUDIO_FORMAT)
            .build()

        audioTrack = AudioTrack.Builder()
            .setAudioAttributes(audioAttributes)
            .setAudioFormat(audioFormat)
            .setBufferSizeInBytes(bufferSize)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
            .build()

        try {
            audioTrack?.setPlaybackRate((SAMPLE_RATE * currentPlaybackSpeed).toInt())
        } catch (e: Exception) {
            Log.w(TAG, "Playback speed is not supported by this audio route", e)
        }
        audioTrack?.play()

        playbackJob = playerScope.launch {
            for (chunk in audioChannel) {
                if (isDubbingMuted || currentVolume <= 0f) continue
                try {
                    // Apply gain once through AudioTrack; do not distort PCM samples in software.
                    audioTrack?.write(chunk, 0, chunk.size)
                } catch (e: Exception) {
                    Log.e(TAG, "Error writing audio chunk", e)
                }
            }
        }
    }

    fun playAudioData(data: ByteArray) {
        // Non-blocking: never let the network callback wait for audio playback.
        audioChannel.trySend(data)
    }

    fun clearPendingAudio() {
        while (audioChannel.tryReceive().isSuccess) { /* discard stale speech */ }
        try {
            audioTrack?.pause()
            audioTrack?.flush()
            audioTrack?.play()
        } catch (e: Exception) {
            Log.w(TAG, "Could not flush pending dubbing audio", e)
        }
    }

    fun setDubbingAudio(volume: Float, isMuted: Boolean) {
        currentVolume = volume.coerceIn(0f, 1f)
        isDubbingMuted = isMuted
        val targetHardwareVolume = if (isMuted) 0f else volume.coerceIn(0f, 1f)
        try {
            audioTrack?.setVolume(targetHardwareVolume)
        } catch (e: Exception) {
            Log.e(TAG, "Error setting dubbing volume", e)
        }
    }

    fun setOriginalMediaAudio(volumeRatio: Float, isMuted: Boolean) {
        // Android does not provide a safe per-source-app volume API for captured playback.
        // Never change the device-wide STREAM_MUSIC level as a workaround.
        Log.d(TAG, "Original source volume preference stored only; per-app source mixing is not available in this player")
    }

    fun stop() {
        playbackJob?.cancel()
        playbackJob = null
        playerScope.cancel()

        try {
            audioTrack?.stop()
            audioTrack?.release()
        } catch (e: Exception) {
            Log.w(TAG, "Error stopping audioTrack", e)
        }
        audioTrack = null
    }
}
