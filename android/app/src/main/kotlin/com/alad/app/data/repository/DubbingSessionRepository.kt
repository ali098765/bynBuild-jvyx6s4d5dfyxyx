package com.alad.app.data.repository

import com.alad.app.core.text.SubtitleTextMerger

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Single source of truth for the real-time dubbing session state.
 * Decouples the Android Service lifecycle from UI components (MainScreen, OverlayWidget).
 */
object DubbingSessionRepository {

    private var isNewTurn = true
    private var isNewSourceTurn = true
    private var currentTranslationTurn = ""
    private var currentSourceTurn = ""

    private val _isDubbingRunning = MutableStateFlow(false)
    val isDubbingRunning: StateFlow<Boolean> = _isDubbingRunning.asStateFlow()

    private val _audioAmplitude = MutableStateFlow(0f)
    val audioAmplitude: StateFlow<Float> = _audioAmplitude.asStateFlow()

    private val _connectionStatus = MutableStateFlow("Disconnected")
    val connectionStatus: StateFlow<String> = _connectionStatus.asStateFlow()
    private val _uploadBytesPerSecond = MutableStateFlow(0L)
    val uploadBytesPerSecond: StateFlow<Long> = _uploadBytesPerSecond.asStateFlow()
    private val _downloadBytesPerSecond = MutableStateFlow(0L)
    val downloadBytesPerSecond: StateFlow<Long> = _downloadBytesPerSecond.asStateFlow()

    // Live translated subtitle text
    private val _liveSubtitleText = MutableStateFlow("")
    val liveSubtitleText: StateFlow<String> = _liveSubtitleText.asStateFlow()

    // Live source audio transcript text (for dual subtitle display)
    private val _liveSourceSubtitleText = MutableStateFlow("")
    val liveSourceSubtitleText: StateFlow<String> = _liveSourceSubtitleText.asStateFlow()

    private val _isSubtitleOverlayVisible = MutableStateFlow(true)
    val isSubtitleOverlayVisible: StateFlow<Boolean> = _isSubtitleOverlayVisible.asStateFlow()

    // Real-time audio mixer session controls
    private val _dubbingVolume = MutableStateFlow(1.0f)
    val dubbingVolume: StateFlow<Float> = _dubbingVolume.asStateFlow()

    private val _isDubbingMuted = MutableStateFlow(false)
    val isDubbingMuted: StateFlow<Boolean> = _isDubbingMuted.asStateFlow()

    private val _originalVolumeRatio = MutableStateFlow(1.0f)
    val originalVolumeRatio: StateFlow<Float> = _originalVolumeRatio.asStateFlow()

    private val _isOriginalMuted = MutableStateFlow(false)
    val isOriginalMuted: StateFlow<Boolean> = _isOriginalMuted.asStateFlow()

    private val _showDualSubtitles = MutableStateFlow(true)
    val showDualSubtitles: StateFlow<Boolean> = _showDualSubtitles.asStateFlow()

    private val _translationDelayMs = MutableStateFlow(0)
    val translationDelayMs: StateFlow<Int> = _translationDelayMs.asStateFlow()
    private val _backgroundTransparency = MutableStateFlow(0f)
    val backgroundTransparency: StateFlow<Float> = _backgroundTransparency.asStateFlow()
    private val _subtitleLines = MutableStateFlow(3)
    val subtitleLines: StateFlow<Int> = _subtitleLines.asStateFlow()
    private val _subtitleFontSize = MutableStateFlow(16f)
    val subtitleFontSize: StateFlow<Float> = _subtitleFontSize.asStateFlow()
    private val _subtitleTextAlpha = MutableStateFlow(1f)
    val subtitleTextAlpha: StateFlow<Float> = _subtitleTextAlpha.asStateFlow()
    private val _subtitleDisplayMode = MutableStateFlow("BOTH")
    val subtitleDisplayMode: StateFlow<String> = _subtitleDisplayMode.asStateFlow()
    private val _subtitleTextColor = MutableStateFlow(0xFFFFFFFF.toInt())
    val subtitleTextColor: StateFlow<Int> = _subtitleTextColor.asStateFlow()
    private val _subtitleBackgroundColor = MutableStateFlow(0xFF080D1A.toInt())
    val subtitleBackgroundColor: StateFlow<Int> = _subtitleBackgroundColor.asStateFlow()
    private val _subtitleLineSpacing = MutableStateFlow(5f)
    val subtitleLineSpacing: StateFlow<Float> = _subtitleLineSpacing.asStateFlow()
    private val _subtitleWordSpacing = MutableStateFlow(0)
    val subtitleWordSpacing: StateFlow<Int> = _subtitleWordSpacing.asStateFlow()

    fun setTranslationDelayMs(value: Int) { _translationDelayMs.value = value.coerceIn(0, 5000) }
    fun setBackgroundTransparency(value: Float) { _backgroundTransparency.value = value.coerceIn(0f, 100f) }
    fun setSubtitleLines(value: Int) { _subtitleLines.value = value.coerceIn(1, 8) }
    fun setSubtitleFontSize(value: Float) { _subtitleFontSize.value = value.coerceIn(10f, 32f) }
    fun setSubtitleTextAlpha(value: Float) { _subtitleTextAlpha.value = value.coerceIn(0f, 1f) }
    fun setSubtitleDisplayMode(value: String) { _subtitleDisplayMode.value = value }
    fun setSubtitleTextColor(value: Int) { _subtitleTextColor.value = value }
    fun setSubtitleBackgroundColor(value: Int) { _subtitleBackgroundColor.value = value }
    fun setSubtitleLineSpacing(value: Float) { _subtitleLineSpacing.value = value.coerceIn(0f, 16f) }
    fun setSubtitleWordSpacing(value: Int) { _subtitleWordSpacing.value = value.coerceIn(0, 3) }

    fun setDubbingRunning(running: Boolean) {
        _isDubbingRunning.value = running
        if (!running) {
            _audioAmplitude.value = 0f
            _connectionStatus.value = "Disconnected"
            setNetworkTraffic(0L, 0L)
            clearSubtitle()
        }
    }

    fun setAudioAmplitude(amplitude: Float) {
        _audioAmplitude.value = amplitude
    }

    fun setConnectionStatus(status: String) {
        _connectionStatus.value = status
    }

    fun setNetworkTraffic(uploadBytesPerSecond: Long, downloadBytesPerSecond: Long) {
        _uploadBytesPerSecond.value = uploadBytesPerSecond.coerceAtLeast(0L)
        _downloadBytesPerSecond.value = downloadBytesPerSecond.coerceAtLeast(0L)
    }

    fun appendSubtitleText(textChunk: String) {
        val trimmed = textChunk.trim()
        if (trimmed.isEmpty()) return
        if (isNewTurn) {
            isNewTurn = false
            currentTranslationTurn = trimmed
            _liveSubtitleText.value = (if (_liveSubtitleText.value.isEmpty()) trimmed else _liveSubtitleText.value + "\n" + trimmed).takeLast(1600)
        } else {
            val updated = SubtitleTextMerger.merge(currentTranslationTurn, trimmed)
            currentTranslationTurn = updated
            val old = _liveSubtitleText.value
            val prefix = old.substringBeforeLast("\n", "")
            _liveSubtitleText.value = (if (prefix.isEmpty()) updated else "$prefix\n$updated").takeLast(1600)
        }
    }

    fun appendSourceSubtitleText(textChunk: String) {
        val trimmed = textChunk.trim()
        if (trimmed.isEmpty()) return
        if (isNewSourceTurn) {
            isNewSourceTurn = false
            currentSourceTurn = trimmed
            _liveSourceSubtitleText.value = (if (_liveSourceSubtitleText.value.isEmpty()) trimmed else _liveSourceSubtitleText.value + "\n" + trimmed).takeLast(1600)
        } else {
            val updated = SubtitleTextMerger.merge(currentSourceTurn, trimmed)
            currentSourceTurn = updated
            val old = _liveSourceSubtitleText.value
            val prefix = old.substringBeforeLast("\n", "")
            _liveSourceSubtitleText.value = (if (prefix.isEmpty()) updated else "$prefix\n$updated").takeLast(1600)
        }
    }

    fun onTurnComplete() {
        isNewTurn = true
        isNewSourceTurn = true
        currentTranslationTurn = ""
        currentSourceTurn = ""
    }

    fun clearSubtitle() {
        _liveSubtitleText.value = ""
        _liveSourceSubtitleText.value = ""
        isNewTurn = true
        isNewSourceTurn = true
        currentTranslationTurn = ""
        currentSourceTurn = ""
    }

    fun toggleSubtitleOverlayVisibility() {
        val newVisibility = !_isSubtitleOverlayVisible.value
        _isSubtitleOverlayVisible.value = newVisibility
    }

    fun setSubtitleOverlayVisibility(visible: Boolean) {
        _isSubtitleOverlayVisible.value = visible
    }

    fun setDubbingVolume(volume: Float) {
        _dubbingVolume.value = volume.coerceIn(0f, 1f)
    }

    fun toggleDubbingMute() {
        _isDubbingMuted.value = !_isDubbingMuted.value
    }

    fun setDubbingMuted(muted: Boolean) {
        _isDubbingMuted.value = muted
    }

    fun setOriginalVolumeRatio(ratio: Float) {
        _originalVolumeRatio.value = ratio.coerceIn(0f, 1f)
    }

    fun toggleOriginalMute() {
        _isOriginalMuted.value = !_isOriginalMuted.value
    }

    fun setOriginalMuted(muted: Boolean) {
        _isOriginalMuted.value = muted
    }

    fun setShowDualSubtitles(show: Boolean) {
        _showDualSubtitles.value = show
    }

    fun resetSession() {
        _isDubbingRunning.value = false
        _audioAmplitude.value = 0f
        _connectionStatus.value = "Disconnected"
        setNetworkTraffic(0L, 0L)
        clearSubtitle()
    }
}
