package com.alad.app.core.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.app.NotificationCompat
import com.alad.app.core.audio.AudioCaptureManager
import com.alad.app.core.audio.AudioPlayerManager
import com.alad.app.core.audio.AudioUtils
import com.alad.app.core.network.ALADWebSocketManager
import com.alad.app.data.repository.DubbingSessionRepository
import com.alad.app.data.repository.UserPreferencesRepository
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.cancel
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class AudioDubbingForegroundService : Service() {

    companion object {
        private const val CHANNEL_ID = "alad_dubbing_channel"
        private const val NOTIFICATION_ID = 101

        const val ACTION_START = "ACTION_START"
        const val ACTION_STOP = "ACTION_STOP"
        const val EXTRA_RESULT_CODE = "EXTRA_RESULT_CODE"
        const val EXTRA_RESULT_DATA = "EXTRA_RESULT_DATA"
        private const val TAG = "DubbingService"

        // Delegated to DubbingSessionRepository for backward compatibility
        val isRunning: StateFlow<Boolean> get() = DubbingSessionRepository.isDubbingRunning
        val audioAmplitude: StateFlow<Float> get() = DubbingSessionRepository.audioAmplitude
    }

    private val coroutineExceptionHandler = CoroutineExceptionHandler { _, throwable ->
        Log.e(TAG, "Unhandled exception in serviceScope", throwable)
    }

    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob() + coroutineExceptionHandler)

    private var mediaProjection: MediaProjection? = null
    private var audioCaptureManager: AudioCaptureManager? = null
    private var audioPlayerManager: AudioPlayerManager? = null
    private var webSocketManager: ALADWebSocketManager? = null
    private var settingsObservationJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action

        when (action) {
            ACTION_START -> {
                val notification = createNotification()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION or ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                    } else {
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
                    }
                    startForeground(NOTIFICATION_ID, notification, serviceType)
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }

                val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, 0)
                val data = intent.getParcelableExtra<Intent>(EXTRA_RESULT_DATA)

                if (resultCode != 0 && data != null) {
                    startDubbing(resultCode, data)
                }
            }
            ACTION_STOP -> {
                stopDubbing()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }

        return START_NOT_STICKY
    }

    private fun startDubbing(resultCode: Int, data: Intent) {
        DubbingSessionRepository.setDubbingRunning(true)
        DubbingSessionRepository.setConnectionStatus("Initializing...")
        DubbingSessionRepository.clearSubtitle()

        val projectionManager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        val projection = projectionManager.getMediaProjection(resultCode, data)
        if (projection == null) {
            Log.e(TAG, "Failed to get MediaProjection! ResultCode: $resultCode")
            DubbingSessionRepository.setConnectionStatus("Capture Denied")
            DubbingSessionRepository.setDubbingRunning(false)
            return
        }

        // CRITICAL FOR ANDROID 14 (API 34): Register MediaProjection.Callback before starting capture
        val projectionCallback = object : MediaProjection.Callback() {
            override fun onStop() {
                Log.d(TAG, "MediaProjection stopped by system")
                serviceScope.launch(Dispatchers.Main) {
                    try {
                        stopDubbing()
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                    } catch (e: Exception) {
                        Log.e(TAG, "Error stopping dubbing from projection callback", e)
                    }
                }
            }
        }
        projection.registerCallback(projectionCallback, Handler(Looper.getMainLooper()))
        mediaProjection = projection

        serviceScope.launch {
            try {
                val repository = UserPreferencesRepository(applicationContext)

                val apiKey = repository.apiKeyFlow.first()
                if (apiKey.isBlank()) {
                    throw IllegalStateException("أدخل مفتاح Gemini API من الإعدادات أولاً")
                }
                // Re-save legacy plaintext keys through the Keystore-backed encrypted writer.
                repository.updateApiKey(apiKey)
                val targetLang = repository.targetLangFlow.first()
                val targetDialect = repository.targetDialectFlow.first()
                val qualityMode = repository.translationQualityModeFlow.first()
                val volumeRatio = repository.volumeRatioFlow.first()
                val isDubbingMuted = repository.isDubbingMutedFlow.first()
                val dubbingSpeed = repository.dubbingSpeedFlow.first()
                // Respect the user's persisted preferences; never force-mute the source.
                val originalVolume = repository.originalVolumeFlow.first()
                val isOriginalMuted = repository.isOriginalMutedFlow.first()
                val voicePersona = repository.voicePersonaFlow.first()
                val dubbingMode = repository.dubbingModeFlow.first()
                val showDualSubtitles = repository.showDualSubtitlesFlow.first()
                DubbingSessionRepository.setTranslationDelayMs(repository.translationDelayFlow.first())
                DubbingSessionRepository.setBackgroundTransparency(repository.backgroundTransparencyFlow.first())
                DubbingSessionRepository.setSubtitleLines(repository.subtitleLinesFlow.first())
                DubbingSessionRepository.setSubtitleFontSize(repository.subtitleFontSizeFlow.first())
                DubbingSessionRepository.setSubtitleTextAlpha(repository.subtitleTextAlphaFlow.first())
                DubbingSessionRepository.setSubtitleDisplayMode(repository.subtitleDisplayModeFlow.first())
                DubbingSessionRepository.setSubtitleTextColor(repository.subtitleTextColorFlow.first())
                DubbingSessionRepository.setSubtitleBackgroundColor(repository.subtitleBackgroundColorFlow.first())
                DubbingSessionRepository.setSubtitleLineSpacing(repository.subtitleLineSpacingFlow.first())
                DubbingSessionRepository.setSubtitleWordSpacing(repository.subtitleWordSpacingFlow.first())

                // Sync repository values into the active session
                DubbingSessionRepository.setDubbingVolume(volumeRatio)
                DubbingSessionRepository.setDubbingMuted(isDubbingMuted)
                DubbingSessionRepository.setOriginalVolumeRatio(originalVolume)
                DubbingSessionRepository.setOriginalMuted(isOriginalMuted)
                DubbingSessionRepository.setShowDualSubtitles(showDualSubtitles)

                val okHttpClient = OkHttpClient.Builder()
                    .pingInterval(15, TimeUnit.SECONDS)
                    .retryOnConnectionFailure(true)
                    .build()

                webSocketManager = ALADWebSocketManager(okHttpClient)
                var activeDubbingMode = dubbingMode
                var activeVoicePersona = voicePersona

                // Initialize AudioPlayerManager if not in SUBTITLE_ONLY mode
                if (dubbingMode != UserPreferencesRepository.MODE_SUBTITLE_ONLY) {
                    audioPlayerManager = AudioPlayerManager()
                    audioPlayerManager?.start()
                    audioPlayerManager?.setVoicePersona(voicePersona)
                    audioPlayerManager?.setDubbingAudio(volumeRatio, isDubbingMuted)
                    audioPlayerManager?.setPlaybackSpeed(dubbingSpeed)
                    audioPlayerManager?.setOriginalMediaAudio(originalVolume, isOriginalMuted)
                }

                webSocketManager?.onStatusChanged = { status ->
                    DubbingSessionRepository.setConnectionStatus(status)
                    if (status.startsWith("Reconnecting") || status.startsWith("Error") || status.startsWith("Disconnected")) {
                        audioPlayerManager?.clearPendingAudio()
                    }
                }
                webSocketManager?.onTrafficRateChanged = { uploaded, downloaded ->
                    DubbingSessionRepository.setNetworkTraffic(uploaded, downloaded)
                }

                webSocketManager?.onTextMessageReceived = { textDelta ->
                    if (activeDubbingMode != UserPreferencesRepository.MODE_AUDIO_ONLY) {
                        serviceScope.launch {
                            val delayMs = DubbingSessionRepository.translationDelayMs.value
                            if (delayMs > 0) kotlinx.coroutines.delay(delayMs.toLong())
                            if (activeDubbingMode != UserPreferencesRepository.MODE_AUDIO_ONLY) {
                                DubbingSessionRepository.appendSubtitleText(textDelta)
                            }
                        }
                    }
                }

                webSocketManager?.onSourceTextReceived = { sourceChunk ->
                    if (activeDubbingMode != UserPreferencesRepository.MODE_AUDIO_ONLY) {
                        DubbingSessionRepository.appendSourceSubtitleText(sourceChunk)
                    }
                }

                webSocketManager?.onTurnComplete = {
                    DubbingSessionRepository.onTurnComplete()
                }

                webSocketManager?.onBinaryMessageReceived = { audioChunk ->
                    if (activeDubbingMode != UserPreferencesRepository.MODE_SUBTITLE_ONLY) {
                        audioPlayerManager?.playAudioData(audioChunk)
                    }
                }

                webSocketManager?.connect(
                    apiKey = apiKey,
                    sourceLang = repository.sourceLangFlow.first(),
                    targetLang = targetLang,
                    voicePersona = voicePersona,
                    dubbingMode = dubbingMode,
                    targetDialect = targetDialect,
                    qualityMode = qualityMode
                )

                // Dynamic observation for audio controls and settings
                settingsObservationJob?.cancel()
                settingsObservationJob = serviceScope.launch {
                    launch { repository.translationDelayFlow.collect { DubbingSessionRepository.setTranslationDelayMs(it) } }
                    launch { repository.backgroundTransparencyFlow.collect { DubbingSessionRepository.setBackgroundTransparency(it) } }
                    launch { repository.subtitleLinesFlow.collect { DubbingSessionRepository.setSubtitleLines(it) } }
                    launch { repository.subtitleFontSizeFlow.collect { DubbingSessionRepository.setSubtitleFontSize(it) } }
                    launch { repository.subtitleTextAlphaFlow.collect { DubbingSessionRepository.setSubtitleTextAlpha(it) } }
                    launch { repository.subtitleDisplayModeFlow.collect { DubbingSessionRepository.setSubtitleDisplayMode(it) } }
                    launch { repository.subtitleTextColorFlow.collect { DubbingSessionRepository.setSubtitleTextColor(it) } }
                    launch { repository.subtitleBackgroundColorFlow.collect { DubbingSessionRepository.setSubtitleBackgroundColor(it) } }
                    launch { repository.subtitleLineSpacingFlow.collect { DubbingSessionRepository.setSubtitleLineSpacing(it) } }
                    launch { repository.subtitleWordSpacingFlow.collect { DubbingSessionRepository.setSubtitleWordSpacing(it) } }
                    launch { repository.dubbingSpeedFlow.collect { audioPlayerManager?.setPlaybackSpeed(it) } }
                    // 1. Reactive dubbing volume updates
                    launch {
                        kotlinx.coroutines.flow.combine(
                            DubbingSessionRepository.dubbingVolume,
                            DubbingSessionRepository.isDubbingMuted
                        ) { vol, muted -> Pair(vol, muted) }.collect { (vol, muted) ->
                            audioPlayerManager?.setDubbingAudio(vol, muted)
                        }
                    }

                    // 2. Reactive original media volume & ducking updates
                    launch {
                        kotlinx.coroutines.flow.combine(
                            DubbingSessionRepository.originalVolumeRatio,
                            DubbingSessionRepository.isOriginalMuted
                        ) { ratio, muted -> Pair(ratio, muted) }.collect { (ratio, muted) ->
                            audioPlayerManager?.setOriginalMediaAudio(ratio, muted)
                        }
                    }

                    // 3. Real-time voice persona timbre shaping without dropping WebSocket
                    launch {
                        repository.voicePersonaFlow.collect { newVoice ->
                            audioPlayerManager?.setVoicePersona(newVoice)
                            if (newVoice != activeVoicePersona) {
                                activeVoicePersona = newVoice
                                val currentKey = repository.apiKeyFlow.first()
                                val currentMode = repository.dubbingModeFlow.first()
                                webSocketManager?.disconnect()
                                webSocketManager?.connect(
                                    apiKey = currentKey,
                                    sourceLang = repository.sourceLangFlow.first(),
                                    targetLang = repository.targetLangFlow.first(),
                                    voicePersona = newVoice,
                                    dubbingMode = currentMode,
                                    targetDialect = repository.targetDialectFlow.first(),
                                    qualityMode = repository.translationQualityModeFlow.first()
                                )
                            }
                        }
                    }

                    // 4. Real-time dubbing mode switching without dropping WebSocket
                    launch {
                        repository.dubbingModeFlow.collect { newMode ->
                            activeDubbingMode = newMode
                            if (newMode == UserPreferencesRepository.MODE_AUDIO_ONLY) {
                                DubbingSessionRepository.clearSubtitle()
                            }
                            if (newMode == UserPreferencesRepository.MODE_SUBTITLE_ONLY) {
                                audioPlayerManager?.stop()
                                audioPlayerManager = null
                            } else if (audioPlayerManager == null) {
                                val player = AudioPlayerManager()
                                player.start()
                                player.setVoicePersona(repository.voicePersonaFlow.first())
                                player.setDubbingAudio(
                                    DubbingSessionRepository.dubbingVolume.value,
                                    DubbingSessionRepository.isDubbingMuted.value
                                )
                                player.setPlaybackSpeed(repository.dubbingSpeedFlow.first())
                                audioPlayerManager = player
                            }
                        }
                    }

                    // Reconnect when the selected speed/accuracy policy changes.
                    launch {
                        var activeQualityMode = qualityMode
                        repository.translationQualityModeFlow.collect { newMode ->
                            if (newMode != activeQualityMode) {
                                activeQualityMode = newMode
                                webSocketManager?.disconnect()
                                webSocketManager?.connect(
                                    apiKey = repository.apiKeyFlow.first(),
                                    sourceLang = repository.sourceLangFlow.first(),
                                    targetLang = repository.targetLangFlow.first(),
                                    voicePersona = repository.voicePersonaFlow.first(),
                                    dubbingMode = repository.dubbingModeFlow.first(),
                                    targetDialect = repository.targetDialectFlow.first(),
                                    qualityMode = newMode
                                )
                            }
                        }
                    }

                    // 5. Reconnect WebSocket ONLY when target language or dialect genuinely changes
                    launch {
                        var activeLang = targetLang
                        var activeDialect = targetDialect
                        kotlinx.coroutines.flow.combine(
                            repository.targetLangFlow,
                            repository.targetDialectFlow
                        ) { lang, dialect -> Pair(lang, dialect) }.collect { (newLang, newDialect) ->
                            if (newLang != activeLang || newDialect != activeDialect) {
                                activeLang = newLang
                                activeDialect = newDialect
                                val currentKey = repository.apiKeyFlow.first()
                                val currentMode = repository.dubbingModeFlow.first()
                                webSocketManager?.disconnect()
                                webSocketManager?.connect(
                                    apiKey = currentKey,
                                    sourceLang = repository.sourceLangFlow.first(),
                                    targetLang = newLang,
                                    voicePersona = repository.voicePersonaFlow.first(),
                                    dubbingMode = currentMode,
                                    targetDialect = newDialect,
                                    qualityMode = repository.translationQualityModeFlow.first()
                                )
                            }
                        }
                    }
                }

                audioCaptureManager = AudioCaptureManager()
                val appUid = applicationInfo.uid
                val selectedPackage = repository.targetAppPackageFlow.first()
                val selectedAppUid = if (selectedPackage.isBlank()) 0 else try {
                    @Suppress("DEPRECATION")
                    packageManager.getApplicationInfo(selectedPackage, 0).uid
                } catch (e: Exception) {
                    DubbingSessionRepository.setConnectionStatus("Selected source app unavailable")
                    throw IllegalStateException("Selected source app is no longer installed", e)
                }

                mediaProjection?.let { projection ->
                    audioCaptureManager?.startCapture(
                        mediaProjection = projection,
                        appUid = appUid,
                        targetAppUid = selectedAppUid,
                        onAudioData = { pcmData ->
                            webSocketManager?.sendAudioData(pcmData)
                            val currentAmp = DubbingSessionRepository.audioAmplitude.value
                            val newAmp = AudioUtils.processPcmAmplitude(pcmData, currentAmp)
                            DubbingSessionRepository.setAudioAmplitude(newAmp)
                        },
                        onCaptureError = { error ->
                            serviceScope.launch(Dispatchers.Main) {
                                DubbingSessionRepository.setConnectionStatus("Audio capture error: ${error.message}")
                                stopDubbing()
                                stopForeground(STOP_FOREGROUND_REMOVE)
                                stopSelf()
                            }
                        }
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error during dubbing session startup", e)
                audioCaptureManager?.stopCapture()
                audioCaptureManager = null
                audioPlayerManager?.stop()
                audioPlayerManager = null
                webSocketManager?.disconnect()
                webSocketManager = null
                settingsObservationJob?.cancel()
                settingsObservationJob = null
                mediaProjection?.stop()
                mediaProjection = null
                DubbingSessionRepository.setDubbingRunning(false)
                DubbingSessionRepository.setConnectionStatus("Error: ${e.message}")
            }
        }
    }

    private fun stopDubbing() {
        DubbingSessionRepository.resetSession()

        audioCaptureManager?.stopCapture()
        audioCaptureManager = null

        audioPlayerManager?.stop()
        audioPlayerManager = null

        webSocketManager?.disconnect()
        webSocketManager = null

        settingsObservationJob?.cancel()
        settingsObservationJob = null

        mediaProjection?.stop()
        mediaProjection = null
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

    override fun onDestroy() {
        super.onDestroy()
        if (DubbingSessionRepository.isDubbingRunning.value) {
            stopDubbing()
        }
        serviceScope.cancel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "Live Dubbing Service"
            val descriptionText = "Capturing and streaming audio for dubbing"
            val importance = NotificationManager.IMPORTANCE_LOW
            val channel = NotificationChannel(CHANNEL_ID, name, importance).apply {
                description = descriptionText
            }
            val notificationManager: NotificationManager =
                getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(): Notification {
        val intent = Intent(this, com.alad.app.MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = android.app.PendingIntent.getActivity(
            this, 0, intent, android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = Intent(this, AudioDubbingForegroundService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = android.app.PendingIntent.getService(
            this, 1, stopIntent, android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("FAYROOZ MOTARJEM")
            .setContentText("الترجمة والدبلجة المباشرة تعملان")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pendingIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Disconnect", stopPendingIntent)
            .setOngoing(true)
            .build()
        }
}
