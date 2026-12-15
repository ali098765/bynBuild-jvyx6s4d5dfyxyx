package com.alad.app.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.alad.app.data.repository.UserPreferencesRepository
import android.util.Log
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class SettingsViewModel(private val repository: UserPreferencesRepository) : ViewModel() {
    private val exceptionHandler = CoroutineExceptionHandler { _, throwable ->
        Log.e("SettingsViewModel", "Unhandled coroutine error", throwable)
    }

    private val _userApiKey = MutableStateFlow("")
    val userApiKey: StateFlow<String> = _userApiKey.asStateFlow()

    private val _volumeRatio = MutableStateFlow(1.0f)
    val volumeRatio: StateFlow<Float> = _volumeRatio.asStateFlow()

    private val _originalVolume = MutableStateFlow(1.0f)
    val originalVolume: StateFlow<Float> = _originalVolume.asStateFlow()

    private val _voicePersona = MutableStateFlow("Kore")
    val voicePersona: StateFlow<String> = _voicePersona.asStateFlow()

    private val _dubbingMode = MutableStateFlow(UserPreferencesRepository.MODE_HYBRID)
    val dubbingMode: StateFlow<String> = _dubbingMode.asStateFlow()

    private val _showDualSubtitles = MutableStateFlow(true)
    val showDualSubtitles: StateFlow<Boolean> = _showDualSubtitles.asStateFlow()
    private val _translationDelay = MutableStateFlow(0f)
    val translationDelay: StateFlow<Float> = _translationDelay.asStateFlow()
    private val _backgroundTransparency = MutableStateFlow(0f)
    val backgroundTransparency: StateFlow<Float> = _backgroundTransparency.asStateFlow()
    private val _subtitleLines = MutableStateFlow(3f)
    val subtitleLines: StateFlow<Float> = _subtitleLines.asStateFlow()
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
    private val _subtitleWordSpacing = MutableStateFlow(0f)
    val subtitleWordSpacing: StateFlow<Float> = _subtitleWordSpacing.asStateFlow()
    private val _dubbingSpeed = MutableStateFlow(1.0f)
    val dubbingSpeed: StateFlow<Float> = _dubbingSpeed.asStateFlow()
    private val _translationQualityMode = MutableStateFlow("AUTO")
    val translationQualityMode: StateFlow<String> = _translationQualityMode.asStateFlow()

    init {
        viewModelScope.launch(exceptionHandler) {
            try {
                _userApiKey.value = repository.apiKeyFlow.first()
                _volumeRatio.value = repository.volumeRatioFlow.first()
                _originalVolume.value = repository.originalVolumeFlow.first()
                _voicePersona.value = repository.voicePersonaFlow.first()
                _dubbingMode.value = repository.dubbingModeFlow.first()
                _showDualSubtitles.value = repository.showDualSubtitlesFlow.first()
                _translationDelay.value = repository.translationDelayFlow.first().toFloat()
                _backgroundTransparency.value = repository.backgroundTransparencyFlow.first()
                _subtitleLines.value = repository.subtitleLinesFlow.first().toFloat()
                _subtitleFontSize.value = repository.subtitleFontSizeFlow.first()
                _subtitleTextAlpha.value = repository.subtitleTextAlphaFlow.first()
                _subtitleDisplayMode.value = repository.subtitleDisplayModeFlow.first()
                _subtitleTextColor.value = repository.subtitleTextColorFlow.first()
                _subtitleBackgroundColor.value = repository.subtitleBackgroundColorFlow.first()
                _subtitleLineSpacing.value = repository.subtitleLineSpacingFlow.first()
                _subtitleWordSpacing.value = repository.subtitleWordSpacingFlow.first().toFloat()
                _dubbingSpeed.value = repository.dubbingSpeedFlow.first()
                _translationQualityMode.value = repository.translationQualityModeFlow.first()
            } catch (e: Exception) {
                Log.e("SettingsViewModel", "Failed to load preferences", e)
            }
        }
    }

    fun updateApiKey(key: String) {
        _userApiKey.value = key
        viewModelScope.launch(exceptionHandler) {
            repository.updateApiKey(key)
        }
    }

    fun updateVoicePersona(voice: String = "Kore") {
        val selected = voice.takeIf { it in UserPreferencesRepository.AVAILABLE_VOICES } ?: "Kore"
        _voicePersona.value = selected
        viewModelScope.launch(exceptionHandler) { repository.updateVoicePersona(selected) }
    }

    fun updateTranslationDelay(value: Float) {
        _translationDelay.value = value
        viewModelScope.launch(exceptionHandler) { repository.updateTranslationDelay(value.toInt()) }
    }
    fun updateBackgroundTransparency(value: Float) {
        _backgroundTransparency.value = value
        viewModelScope.launch(exceptionHandler) { repository.updateBackgroundTransparency(value) }
    }
    fun updateSubtitleLines(value: Float) {
        _subtitleLines.value = value
        viewModelScope.launch(exceptionHandler) { repository.updateSubtitleLines(value.toInt()) }
    }
    fun updateSubtitleFontSize(value: Float) {
        _subtitleFontSize.value = value
        viewModelScope.launch(exceptionHandler) { repository.updateSubtitleFontSize(value) }
    }
    fun updateSubtitleTextAlpha(value: Float) {
        _subtitleTextAlpha.value = value
        viewModelScope.launch(exceptionHandler) { repository.updateSubtitleTextAlpha(value) }
    }
    fun updateSubtitleDisplayMode(value: String) {
        _subtitleDisplayMode.value = value
        viewModelScope.launch(exceptionHandler) { repository.updateSubtitleDisplayMode(value) }
    }
    fun updateSubtitleTextColor(value: Int) {
        _subtitleTextColor.value = value
        viewModelScope.launch(exceptionHandler) { repository.updateSubtitleTextColor(value) }
    }
    fun updateSubtitleBackgroundColor(value: Int) {
        _subtitleBackgroundColor.value = value
        viewModelScope.launch(exceptionHandler) { repository.updateSubtitleBackgroundColor(value) }
    }
    fun updateSubtitleLineSpacing(value: Float) {
        _subtitleLineSpacing.value = value
        viewModelScope.launch(exceptionHandler) { repository.updateSubtitleLineSpacing(value) }
    }
    fun updateSubtitleWordSpacing(value: Float) {
        _subtitleWordSpacing.value = value
        viewModelScope.launch(exceptionHandler) { repository.updateSubtitleWordSpacing(value.toInt()) }
    }
    fun updateDubbingSpeed(value: Float) {
        _dubbingSpeed.value = value
        viewModelScope.launch(exceptionHandler) { repository.updateDubbingSpeed(value) }
    }
    fun updateTranslationQualityMode(value: String) {
        val selected = value.takeIf { it in setOf("AUTO", "FAST", "ACCURATE") } ?: "AUTO"
        _translationQualityMode.value = selected
        viewModelScope.launch(exceptionHandler) { repository.updateTranslationQualityMode(selected) }
    }

    fun updateDubbingMode(mode: String) {
        _dubbingMode.value = mode
        viewModelScope.launch(exceptionHandler) {
            repository.updateDubbingMode(mode)
        }
    }

    fun updateShowDualSubtitles(show: Boolean) {
        _showDualSubtitles.value = show
        viewModelScope.launch(exceptionHandler) {
            repository.updateShowDualSubtitles(show)
            com.alad.app.data.repository.DubbingSessionRepository.setShowDualSubtitles(show)
        }
    }

    fun saveSettings() {
        viewModelScope.launch(exceptionHandler) {
            try {
                repository.updateApiKey(_userApiKey.value)
                repository.updateVoicePersona(_voicePersona.value)
                repository.updateDubbingMode(_dubbingMode.value)
                repository.updateShowDualSubtitles(_showDualSubtitles.value)
            } catch (e: Exception) {
                Log.e("SettingsViewModel", "Failed to save preferences", e)
            }
        }
    }
}

class SettingsViewModelFactory(private val repository: UserPreferencesRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(SettingsViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return SettingsViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
