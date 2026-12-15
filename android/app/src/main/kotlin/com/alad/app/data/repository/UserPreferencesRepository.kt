package com.alad.app.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.alad.app.data.security.ApiKeyCipher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONObject

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "alad_settings")

class UserPreferencesRepository(private val context: Context) {
    companion object {
        val API_KEY = stringPreferencesKey("api_key")
        val SOURCE_LANG = stringPreferencesKey("source_lang")
        val TARGET_LANG = stringPreferencesKey("target_lang")
        val TARGET_DIALECT = stringPreferencesKey("target_dialect")
        val TARGET_APP_PACKAGE = stringPreferencesKey("target_app_package")
        val VOLUME_RATIO = floatPreferencesKey("volume_ratio")
        val IS_DUBBING_MUTED = booleanPreferencesKey("is_dubbing_muted")
        val ORIGINAL_VOLUME = floatPreferencesKey("original_volume")
        val IS_ORIGINAL_MUTED = booleanPreferencesKey("is_original_muted")
        val VOICE_PERSONA = stringPreferencesKey("voice_persona")
        val DUBBING_MODE = stringPreferencesKey("dubbing_mode")
        val SHOW_DUAL_SUBTITLES = booleanPreferencesKey("show_dual_subtitles")
        val TRANSLATION_DELAY_MS = intPreferencesKey("translation_delay_ms")
        val BACKGROUND_TRANSPARENCY = floatPreferencesKey("background_transparency")
        val SUBTITLE_LINES = intPreferencesKey("subtitle_lines")
        val SUBTITLE_FONT_SIZE = floatPreferencesKey("subtitle_font_size")
        val SUBTITLE_TEXT_ALPHA = floatPreferencesKey("subtitle_text_alpha")
        val SUBTITLE_DISPLAY_MODE = stringPreferencesKey("subtitle_display_mode")
        val SUBTITLE_TEXT_COLOR = intPreferencesKey("subtitle_text_color")
        val SUBTITLE_BACKGROUND_COLOR = intPreferencesKey("subtitle_background_color")
        val SUBTITLE_LINE_SPACING = floatPreferencesKey("subtitle_line_spacing")
        val SUBTITLE_WORD_SPACING = intPreferencesKey("subtitle_word_spacing")
        val DUBBING_SPEED = floatPreferencesKey("dubbing_speed")
        val TRANSLATION_QUALITY_MODE = stringPreferencesKey("translation_quality_mode")

        const val MODE_HYBRID = "HYBRID"
        const val MODE_AUDIO_ONLY = "AUDIO_ONLY"
        const val MODE_SUBTITLE_ONLY = "SUBTITLE_ONLY"
        val AVAILABLE_VOICES = listOf("Zephyr", "Kore", "Orus", "Autonoe", "Umbriel", "Erinome", "Laomedeia", "Schedar", "Achird", "Sadachbia", "Puck", "Fenrir", "Aoede", "Enceladus", "Algieba", "Algenib", "Achernar", "Gacrux", "Zubenelgenubi", "Sadaltager", "Charon", "Leda", "Callirrhoe", "Iapetus", "Despina", "Rasalgethi", "Alnilam", "Pulcherrima", "Vindemiatrix", "Sulafat")
    }

    val apiKeyFlow: Flow<String> = context.dataStore.data.map { ApiKeyCipher.decryptOrLegacy(it[API_KEY] ?: "") }.distinctUntilChanged()
    val sourceLangFlow: Flow<String> = context.dataStore.data.map { it[SOURCE_LANG] ?: "" }.distinctUntilChanged()
    val targetLangFlow: Flow<String> = context.dataStore.data.map { it[TARGET_LANG] ?: "ar" }.distinctUntilChanged()
    val targetDialectFlow: Flow<String> = context.dataStore.data.map { it[TARGET_DIALECT] ?: "iraqi" }.distinctUntilChanged()
    val targetAppPackageFlow: Flow<String> = context.dataStore.data.map { it[TARGET_APP_PACKAGE] ?: "" }.distinctUntilChanged()
    val volumeRatioFlow: Flow<Float> = context.dataStore.data.map { it[VOLUME_RATIO] ?: 1.0f }.distinctUntilChanged()
    val isDubbingMutedFlow: Flow<Boolean> = context.dataStore.data.map { it[IS_DUBBING_MUTED] ?: false }.distinctUntilChanged()
    val originalVolumeFlow: Flow<Float> = context.dataStore.data.map { it[ORIGINAL_VOLUME] ?: 1.0f }.distinctUntilChanged()
    val isOriginalMutedFlow: Flow<Boolean> = context.dataStore.data.map { it[IS_ORIGINAL_MUTED] ?: false }.distinctUntilChanged()
    val voicePersonaFlow: Flow<String> = context.dataStore.data.map { it[VOICE_PERSONA]?.takeIf { voice -> voice in AVAILABLE_VOICES } ?: "Kore" }.distinctUntilChanged()
    val dubbingModeFlow: Flow<String> = context.dataStore.data.map { it[DUBBING_MODE] ?: MODE_HYBRID }.distinctUntilChanged()
    val showDualSubtitlesFlow: Flow<Boolean> = context.dataStore.data.map { it[SHOW_DUAL_SUBTITLES] ?: true }.distinctUntilChanged()
    val translationDelayFlow: Flow<Int> = context.dataStore.data.map { it[TRANSLATION_DELAY_MS] ?: 0 }.distinctUntilChanged()
    val backgroundTransparencyFlow: Flow<Float> = context.dataStore.data.map { it[BACKGROUND_TRANSPARENCY] ?: 0f }.distinctUntilChanged()
    val subtitleLinesFlow: Flow<Int> = context.dataStore.data.map { it[SUBTITLE_LINES] ?: 3 }.distinctUntilChanged()
    val subtitleFontSizeFlow: Flow<Float> = context.dataStore.data.map { it[SUBTITLE_FONT_SIZE] ?: 16f }.distinctUntilChanged()
    val subtitleTextAlphaFlow: Flow<Float> = context.dataStore.data.map { it[SUBTITLE_TEXT_ALPHA] ?: 1f }.distinctUntilChanged()
    val subtitleDisplayModeFlow: Flow<String> = context.dataStore.data.map { it[SUBTITLE_DISPLAY_MODE] ?: "BOTH" }.distinctUntilChanged()
    val subtitleTextColorFlow: Flow<Int> = context.dataStore.data.map { it[SUBTITLE_TEXT_COLOR] ?: 0xFFFFFFFF.toInt() }.distinctUntilChanged()
    val subtitleBackgroundColorFlow: Flow<Int> = context.dataStore.data.map { it[SUBTITLE_BACKGROUND_COLOR] ?: 0xFF080D1A.toInt() }.distinctUntilChanged()
    val subtitleLineSpacingFlow: Flow<Float> = context.dataStore.data.map { it[SUBTITLE_LINE_SPACING] ?: 5f }.distinctUntilChanged()
    val subtitleWordSpacingFlow: Flow<Int> = context.dataStore.data.map { it[SUBTITLE_WORD_SPACING] ?: 0 }.distinctUntilChanged()
    val dubbingSpeedFlow: Flow<Float> = context.dataStore.data.map { it[DUBBING_SPEED] ?: 1f }.distinctUntilChanged()
    val translationQualityModeFlow: Flow<String> = context.dataStore.data.map { it[TRANSLATION_QUALITY_MODE] ?: "AUTO" }.distinctUntilChanged()

    suspend fun updateApiKey(key: String) { context.dataStore.edit { it[API_KEY] = ApiKeyCipher.encrypt(key) } }
    suspend fun updateSourceLang(value: String) { context.dataStore.edit { it[SOURCE_LANG] = value.trim() }; persistCurrentProfile() }
    suspend fun updateTargetLang(value: String) { context.dataStore.edit { it[TARGET_LANG] = value }; persistCurrentProfile() }
    suspend fun updateTargetDialect(value: String) { context.dataStore.edit { it[TARGET_DIALECT] = value }; persistCurrentProfile() }
    suspend fun updateVolumeRatio(value: Float) { context.dataStore.edit { it[VOLUME_RATIO] = value.coerceIn(0f, 1f) }; persistCurrentProfile() }
    suspend fun updateDubbingMuted(value: Boolean) { context.dataStore.edit { it[IS_DUBBING_MUTED] = value }; persistCurrentProfile() }
    suspend fun updateOriginalVolume(value: Float) { context.dataStore.edit { it[ORIGINAL_VOLUME] = value.coerceIn(0f, 1f) }; persistCurrentProfile() }
    suspend fun updateOriginalMuted(value: Boolean) { context.dataStore.edit { it[IS_ORIGINAL_MUTED] = value }; persistCurrentProfile() }
    suspend fun updateVoicePersona(value: String) { context.dataStore.edit { it[VOICE_PERSONA] = value.takeIf { voice -> voice in AVAILABLE_VOICES } ?: "Kore" }; persistCurrentProfile() }
    suspend fun updateDubbingMode(value: String) { context.dataStore.edit { it[DUBBING_MODE] = value.takeIf { mode -> mode in setOf(MODE_HYBRID, MODE_AUDIO_ONLY, MODE_SUBTITLE_ONLY) } ?: MODE_HYBRID }; persistCurrentProfile() }
    suspend fun updateShowDualSubtitles(value: Boolean) { context.dataStore.edit { it[SHOW_DUAL_SUBTITLES] = value }; persistCurrentProfile() }
    suspend fun updateTranslationDelay(value: Int) { context.dataStore.edit { it[TRANSLATION_DELAY_MS] = value.coerceIn(0, 5000) }; persistCurrentProfile() }
    suspend fun updateBackgroundTransparency(value: Float) { context.dataStore.edit { it[BACKGROUND_TRANSPARENCY] = value.coerceIn(0f, 100f) }; persistCurrentProfile() }
    suspend fun updateSubtitleLines(value: Int) { context.dataStore.edit { it[SUBTITLE_LINES] = value.coerceIn(1, 8) }; persistCurrentProfile() }
    suspend fun updateSubtitleFontSize(value: Float) { context.dataStore.edit { it[SUBTITLE_FONT_SIZE] = value.coerceIn(10f, 32f) }; persistCurrentProfile() }
    suspend fun updateSubtitleTextAlpha(value: Float) { context.dataStore.edit { it[SUBTITLE_TEXT_ALPHA] = value.coerceIn(0f, 1f) }; persistCurrentProfile() }
    suspend fun updateSubtitleDisplayMode(value: String) { context.dataStore.edit { it[SUBTITLE_DISPLAY_MODE] = value.takeIf { mode -> mode in setOf("BOTH", "SOURCE", "TRANSLATION") } ?: "BOTH" }; persistCurrentProfile() }
    suspend fun updateSubtitleTextColor(value: Int) { context.dataStore.edit { it[SUBTITLE_TEXT_COLOR] = value }; persistCurrentProfile() }
    suspend fun updateSubtitleBackgroundColor(value: Int) { context.dataStore.edit { it[SUBTITLE_BACKGROUND_COLOR] = value }; persistCurrentProfile() }
    suspend fun updateSubtitleLineSpacing(value: Float) { context.dataStore.edit { it[SUBTITLE_LINE_SPACING] = value.coerceIn(0f, 16f) }; persistCurrentProfile() }
    suspend fun updateSubtitleWordSpacing(value: Int) { context.dataStore.edit { it[SUBTITLE_WORD_SPACING] = value.coerceIn(0, 3) }; persistCurrentProfile() }
    suspend fun updateDubbingSpeed(value: Float) { context.dataStore.edit { it[DUBBING_SPEED] = value.coerceIn(0.75f, 1.25f) }; persistCurrentProfile() }
    suspend fun updateTranslationQualityMode(value: String) { context.dataStore.edit { it[TRANSLATION_QUALITY_MODE] = value.takeIf { mode -> mode in setOf("AUTO", "FAST", "ACCURATE") } ?: "AUTO" }; persistCurrentProfile() }

    suspend fun updateTargetAppPackage(packageName: String) {
        val oldPackage = targetAppPackageFlow.first()
        if (oldPackage == packageName) return
        persistProfile(oldPackage)
        context.dataStore.edit { it[TARGET_APP_PACKAGE] = packageName }
        restoreProfile(packageName, resetIfMissing = oldPackage.isNotBlank())
    }

    private suspend fun persistCurrentProfile() = persistProfile(targetAppPackageFlow.first())

    private suspend fun persistProfile(packageName: String) {
        val profileKey = packageName.ifBlank { "__default__" }
        val p = context.dataStore.data.first()
        val profile = JSONObject().apply {
            put("sourceLang", p[SOURCE_LANG] ?: "")
            put("targetLang", p[TARGET_LANG] ?: "ar")
            put("dialect", p[TARGET_DIALECT] ?: "iraqi")
            put("dubVolume", p[VOLUME_RATIO] ?: 1f)
            put("dubMuted", p[IS_DUBBING_MUTED] ?: false)
            put("originalVolume", p[ORIGINAL_VOLUME] ?: 1f)
            put("originalMuted", p[IS_ORIGINAL_MUTED] ?: false)
            put("voice", p[VOICE_PERSONA] ?: "Kore")
            put("mode", p[DUBBING_MODE] ?: MODE_HYBRID)
            put("dual", p[SHOW_DUAL_SUBTITLES] ?: true)
            put("delayMs", p[TRANSLATION_DELAY_MS] ?: 0)
            put("backgroundTransparency", p[BACKGROUND_TRANSPARENCY] ?: 0f)
            put("subtitleLines", p[SUBTITLE_LINES] ?: 3)
            put("fontSize", p[SUBTITLE_FONT_SIZE] ?: 16f)
            put("textAlpha", p[SUBTITLE_TEXT_ALPHA] ?: 1f)
            put("displayMode", p[SUBTITLE_DISPLAY_MODE] ?: "BOTH")
            put("textColor", p[SUBTITLE_TEXT_COLOR] ?: -1)
            put("backgroundColor", p[SUBTITLE_BACKGROUND_COLOR] ?: 0xFF080D1A.toInt())
            put("lineSpacing", p[SUBTITLE_LINE_SPACING] ?: 5f)
            put("wordSpacing", p[SUBTITLE_WORD_SPACING] ?: 0)
            put("dubbingSpeed", p[DUBBING_SPEED] ?: 1f)
            put("quality", p[TRANSLATION_QUALITY_MODE] ?: "AUTO")
            val geometry = context.getSharedPreferences("subtitle_overlay_geometry", Context.MODE_PRIVATE)
            if (geometry.contains("x")) put("overlayX", geometry.getInt("x", 0))
            if (geometry.contains("y")) put("overlayY", geometry.getInt("y", 0))
            if (geometry.contains("width")) put("overlayWidth", geometry.getInt("width", 0))
            if (geometry.contains("height")) put("overlayHeight", geometry.getInt("height", 0))
        }
        context.getSharedPreferences("fayrooz_app_profiles", Context.MODE_PRIVATE)
            .edit().putString("profile:$profileKey", profile.toString()).apply()
    }

    private suspend fun restoreProfile(packageName: String, resetIfMissing: Boolean) {
        val profileKey = packageName.ifBlank { "__default__" }
        val raw = context.getSharedPreferences("fayrooz_app_profiles", Context.MODE_PRIVATE)
            .getString("profile:$profileKey", null)
        if (raw == null) {
            if (resetIfMissing) context.dataStore.edit { prefs ->
                prefs[SOURCE_LANG] = ""
                prefs[TARGET_LANG] = "ar"
                prefs[TARGET_DIALECT] = "iraqi"
                prefs[VOLUME_RATIO] = 1f
                prefs[IS_DUBBING_MUTED] = false
                prefs[ORIGINAL_VOLUME] = 1f
                prefs[IS_ORIGINAL_MUTED] = false
                prefs[VOICE_PERSONA] = "Kore"
                prefs[DUBBING_MODE] = MODE_HYBRID
                prefs[SHOW_DUAL_SUBTITLES] = true
                prefs[TRANSLATION_DELAY_MS] = 0
                prefs[BACKGROUND_TRANSPARENCY] = 0f
                prefs[SUBTITLE_LINES] = 3
                prefs[SUBTITLE_FONT_SIZE] = 16f
                prefs[SUBTITLE_TEXT_ALPHA] = 1f
                prefs[SUBTITLE_DISPLAY_MODE] = "BOTH"
                prefs[SUBTITLE_TEXT_COLOR] = 0xFFFFFFFF.toInt()
                prefs[SUBTITLE_BACKGROUND_COLOR] = 0xFF080D1A.toInt()
                prefs[SUBTITLE_LINE_SPACING] = 5f
                prefs[SUBTITLE_WORD_SPACING] = 0
                prefs[DUBBING_SPEED] = 1f
                prefs[TRANSLATION_QUALITY_MODE] = "AUTO"
            }
            if (resetIfMissing) context.getSharedPreferences("subtitle_overlay_geometry", Context.MODE_PRIVATE).edit().clear().apply()
            return
        }
        val p = JSONObject(raw)
        context.dataStore.edit { prefs ->
            prefs[SOURCE_LANG] = p.optString("sourceLang", "")
            prefs[TARGET_LANG] = p.optString("targetLang", "ar")
            prefs[TARGET_DIALECT] = p.optString("dialect", "iraqi")
            prefs[VOLUME_RATIO] = p.optDouble("dubVolume", 1.0).toFloat().coerceIn(0f, 1f)
            prefs[IS_DUBBING_MUTED] = p.optBoolean("dubMuted", false)
            prefs[ORIGINAL_VOLUME] = p.optDouble("originalVolume", 1.0).toFloat().coerceIn(0f, 1f)
            prefs[IS_ORIGINAL_MUTED] = p.optBoolean("originalMuted", false)
            prefs[VOICE_PERSONA] = p.optString("voice", "Kore").takeIf { it in AVAILABLE_VOICES } ?: "Kore"
            prefs[DUBBING_MODE] = p.optString("mode", MODE_HYBRID).takeIf { it in setOf(MODE_HYBRID, MODE_AUDIO_ONLY, MODE_SUBTITLE_ONLY) } ?: MODE_HYBRID
            prefs[SHOW_DUAL_SUBTITLES] = p.optBoolean("dual", true)
            prefs[TRANSLATION_DELAY_MS] = p.optInt("delayMs", 0).coerceIn(0, 5000)
            prefs[BACKGROUND_TRANSPARENCY] = p.optDouble("backgroundTransparency", 0.0).toFloat().coerceIn(0f, 100f)
            prefs[SUBTITLE_LINES] = p.optInt("subtitleLines", 3).coerceIn(1, 8)
            prefs[SUBTITLE_FONT_SIZE] = p.optDouble("fontSize", 16.0).toFloat().coerceIn(10f, 32f)
            prefs[SUBTITLE_TEXT_ALPHA] = p.optDouble("textAlpha", 1.0).toFloat().coerceIn(0f, 1f)
            prefs[SUBTITLE_DISPLAY_MODE] = p.optString("displayMode", "BOTH").takeIf { it in setOf("BOTH", "SOURCE", "TRANSLATION") } ?: "BOTH"
            prefs[SUBTITLE_TEXT_COLOR] = p.optInt("textColor", -1)
            prefs[SUBTITLE_BACKGROUND_COLOR] = p.optInt("backgroundColor", 0xFF080D1A.toInt())
            prefs[SUBTITLE_LINE_SPACING] = p.optDouble("lineSpacing", 5.0).toFloat().coerceIn(0f, 16f)
            prefs[SUBTITLE_WORD_SPACING] = p.optInt("wordSpacing", 0).coerceIn(0, 3)
            prefs[DUBBING_SPEED] = p.optDouble("dubbingSpeed", 1.0).toFloat().coerceIn(0.75f, 1.25f)
            prefs[TRANSLATION_QUALITY_MODE] = p.optString("quality", "AUTO").takeIf { it in setOf("AUTO", "FAST", "ACCURATE") } ?: "AUTO"
        }
        val geometry = context.getSharedPreferences("subtitle_overlay_geometry", Context.MODE_PRIVATE).edit().clear()
        if (p.has("overlayX")) geometry.putInt("x", p.optInt("overlayX"))
        if (p.has("overlayY")) geometry.putInt("y", p.optInt("overlayY"))
        if (p.has("overlayWidth")) geometry.putInt("width", p.optInt("overlayWidth"))
        if (p.has("overlayHeight")) geometry.putInt("height", p.optInt("overlayHeight"))
        geometry.apply()
    }
}
