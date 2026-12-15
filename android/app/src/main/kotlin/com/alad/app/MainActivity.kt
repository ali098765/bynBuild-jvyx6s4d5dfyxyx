package com.alad.app

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.alad.app.core.service.AudioDubbingForegroundService
import com.alad.app.core.service.OverlayWidgetService
import com.alad.app.data.repository.DubbingSessionRepository
import com.alad.app.data.repository.UserPreferencesRepository
import com.alad.app.data.repository.UserPreferencesRepository.Companion.MODE_AUDIO_ONLY
import com.alad.app.data.repository.UserPreferencesRepository.Companion.MODE_HYBRID
import com.alad.app.data.repository.UserPreferencesRepository.Companion.MODE_SUBTITLE_ONLY
import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodChannel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainActivity : FlutterActivity() {
    private val channelName = "com.fayrooz.motarjem/native"
    private val repository by lazy { UserPreferencesRepository(applicationContext) }
    private val activityScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var nativeChannel: MethodChannel? = null
    private var pendingOpenSettings = false
    private var pendingCaptureResult: MethodChannel.Result? = null
    private val requestCaptureCode = 7801
    private val requestPermissionsCode = 7802

    override fun onCreate(savedInstanceState: Bundle?) {
        pendingOpenSettings = intent?.getBooleanExtra("open_settings", false) == true
        super.onCreate(savedInstanceState)
    }

    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)
        nativeChannel = MethodChannel(flutterEngine.dartExecutor.binaryMessenger, channelName)
        nativeChannel?.setMethodCallHandler { call, result ->
            when (call.method) {
                "consumeOpenSettings" -> {
                    val shouldOpen = pendingOpenSettings
                    pendingOpenSettings = false
                    result.success(shouldOpen)
                }
                "getSettings" -> activityScope.launch {
                    try { result.success(readSettings()) } catch (e: Exception) { result.error("SETTINGS", e.message, null) }
                }
                "saveSetting" -> activityScope.launch {
                    try { saveSetting(call.argument<String>("key") ?: "", call.argument<Any>("value")); result.success(true) }
                    catch (e: Exception) { result.error("SAVE_SETTING", e.message, null) }
                }
                "requestCapture" -> requestCapture(result)
                "stopCapture" -> {
                    startService(Intent(this, AudioDubbingForegroundService::class.java).apply { action = AudioDubbingForegroundService.ACTION_STOP })
                    stopService(Intent(this, OverlayWidgetService::class.java))
                    result.success(true)
                }
                "runtimeStatus" -> result.success(mapOf(
                    "running" to AudioDubbingForegroundService.isRunning.value,
                    "connection" to DubbingSessionRepository.connectionStatus.value,
                    "uploadBps" to DubbingSessionRepository.uploadBytesPerSecond.value,
                    "downloadBps" to DubbingSessionRepository.downloadBytesPerSecond.value,
                    "translation" to DubbingSessionRepository.liveSubtitleText.value,
                    "source" to DubbingSessionRepository.liveSourceSubtitleText.value,
                    "overlay" to OverlayWidgetService.isWidgetActive.value
                ))
                "requestOverlayPermission" -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
                        startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                        result.success(false)
                    } else result.success(true)
                }
                "startOverlay" -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
                        result.error("OVERLAY_PERMISSION", "يجب منح إذن الظهور فوق التطبيقات أولاً.", null)
                    } else { startService(Intent(this, OverlayWidgetService::class.java)); result.success(true) }
                }
                "stopOverlay" -> { stopService(Intent(this, OverlayWidgetService::class.java)); result.success(true) }
                "shareErrorReport" -> {
                    val report = "FAYROOZ MOTARJEM error report\n" +
                        "Android: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})\n" +
                        "Device: ${Build.MANUFACTURER} ${Build.MODEL}\n" +
                        "App version: 2.0.0\n" +
                        "Connection: ${DubbingSessionRepository.connectionStatus.value}\n" +
                        "Capture running: ${AudioDubbingForegroundService.isRunning.value}\n" +
                        "Note: no API key, audio, transcript, or personal history is included."
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "FAYROOZ MOTARJEM error report")
                        putExtra(Intent.EXTRA_TEXT, report)
                    }
                    startActivity(Intent.createChooser(send, "مشاركة تقرير الخطأ"))
                    result.success(true)
                }
                "availableVoices" -> result.success(UserPreferencesRepository.AVAILABLE_VOICES)
                "listCaptureApps" -> {
                    @Suppress("DEPRECATION")
                    val launchIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                    @Suppress("DEPRECATION")
                    val apps = packageManager.queryIntentActivities(launchIntent, 0)
                        .filter { it.activityInfo.packageName != packageName }
                        .distinctBy { it.activityInfo.packageName }
                        .map { mapOf("label" to it.loadLabel(packageManager).toString(), "packageName" to it.activityInfo.packageName) }
                        .sortedBy { (it["label"] ?: "").lowercase() }
                    result.success(apps)
                }
                else -> result.notImplemented()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra("open_settings", false)) {
            pendingOpenSettings = true
            nativeChannel?.let { channel ->
                channel.invokeMethod("openSettings", null)
                pendingOpenSettings = false
            }
        }
    }

    private suspend fun readSettings(): Map<String, Any?> = mapOf(
        "apiKey" to repository.apiKeyFlow.first(),
        "sourceLang" to repository.sourceLangFlow.first(),
        "targetLang" to repository.targetLangFlow.first(),
        "dialect" to repository.targetDialectFlow.first(),
        "targetApp" to repository.targetAppPackageFlow.first(),
        "dubVolume" to repository.volumeRatioFlow.first(),
        "dubMuted" to repository.isDubbingMutedFlow.first(),
        "originalVolume" to repository.originalVolumeFlow.first(),
        "originalMuted" to repository.isOriginalMutedFlow.first(),
        "voice" to repository.voicePersonaFlow.first(),
        "mode" to repository.dubbingModeFlow.first(),
        "quality" to repository.translationQualityModeFlow.first(),
        "delayMs" to repository.translationDelayFlow.first(),
        "subtitleLines" to repository.subtitleLinesFlow.first(),
        "fontSize" to repository.subtitleFontSizeFlow.first(),
        "textAlpha" to repository.subtitleTextAlphaFlow.first(),
        "backgroundTransparency" to repository.backgroundTransparencyFlow.first(),
        "displayMode" to repository.subtitleDisplayModeFlow.first(),
        "textColor" to (repository.subtitleTextColorFlow.first().toLong() and 0xFFFFFFFFL),
        "backgroundColor" to (repository.subtitleBackgroundColorFlow.first().toLong() and 0xFFFFFFFFL),
        "lineSpacing" to repository.subtitleLineSpacingFlow.first(),
        "wordSpacing" to repository.subtitleWordSpacingFlow.first(),
        "dubbingSpeed" to repository.dubbingSpeedFlow.first()
    )

    private suspend fun saveSetting(key: String, value: Any?) {
        when (key) {
            "apiKey" -> repository.updateApiKey(value as? String ?: "")
            "sourceLang" -> repository.updateSourceLang(value as? String ?: "")
            "targetLang" -> repository.updateTargetLang(value as? String ?: "ar")
            "dialect" -> repository.updateTargetDialect(value as? String ?: "iraqi")
            "targetApp" -> repository.updateTargetAppPackage(value as? String ?: "")
            "dubVolume" -> repository.updateVolumeRatio((value as Number).toFloat().coerceIn(0f, 1f))
            "dubMuted" -> repository.updateDubbingMuted(value as Boolean)
            "originalVolume" -> repository.updateOriginalVolume((value as Number).toFloat().coerceIn(0f, 1f))
            "originalMuted" -> repository.updateOriginalMuted(value as Boolean)
            "voice" -> repository.updateVoicePersona(value as? String ?: "Kore")
            "mode" -> repository.updateDubbingMode((value as? String)?.takeIf { it in listOf(MODE_HYBRID, MODE_AUDIO_ONLY, MODE_SUBTITLE_ONLY) } ?: MODE_HYBRID)
            "quality" -> repository.updateTranslationQualityMode(value as? String ?: "AUTO")
            "delayMs" -> repository.updateTranslationDelay((value as Number).toInt())
            "subtitleLines" -> repository.updateSubtitleLines((value as Number).toInt())
            "fontSize" -> repository.updateSubtitleFontSize((value as Number).toFloat())
            "textAlpha" -> repository.updateSubtitleTextAlpha((value as Number).toFloat())
            "backgroundTransparency" -> repository.updateBackgroundTransparency((value as Number).toFloat())
            "displayMode" -> repository.updateSubtitleDisplayMode(value as? String ?: "BOTH")
            "textColor" -> repository.updateSubtitleTextColor((value as Number).toInt())
            "backgroundColor" -> repository.updateSubtitleBackgroundColor((value as Number).toInt())
            "lineSpacing" -> repository.updateSubtitleLineSpacing((value as Number).toFloat())
            "wordSpacing" -> repository.updateSubtitleWordSpacing((value as Number).toInt())
            "dubbingSpeed" -> repository.updateDubbingSpeed((value as Number).toFloat())
            else -> throw IllegalArgumentException("إعداد غير معروف: $key")
        }
    }

    private fun requestCapture(result: MethodChannel.Result) {
        if (pendingCaptureResult != null) { result.error("BUSY", "طلب التقاط آخر قيد التنفيذ.", null); return }
        pendingCaptureResult = result
        val missing = mutableListOf<String>()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) missing.add(Manifest.permission.RECORD_AUDIO)
        if (missing.isEmpty()) launchProjection() else {
            @Suppress("DEPRECATION")
            requestPermissions(missing.toTypedArray(), requestPermissionsCode)
        }
    }

    private fun launchProjection() {
        val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        @Suppress("DEPRECATION")
        startActivityForResult(manager.createScreenCaptureIntent(), requestCaptureCode)
    }

    @Deprecated("Deprecated in Android, retained for the MediaProjection consent activity")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != requestCaptureCode) return
        val callback = pendingCaptureResult
        pendingCaptureResult = null
        if (resultCode == Activity.RESULT_OK && data != null) {
            val serviceIntent = Intent(this, AudioDubbingForegroundService::class.java).apply {
                action = AudioDubbingForegroundService.ACTION_START
                putExtra(AudioDubbingForegroundService.EXTRA_RESULT_CODE, resultCode)
                putExtra(AudioDubbingForegroundService.EXTRA_RESULT_DATA, data)
            }
            ContextCompat.startForegroundService(this, serviceIntent)
            callback?.success(mapOf("started" to true))
        } else callback?.error("CAPTURE_DENIED", "تم رفض إذن التقاط صوت الجهاز.", null)
    }

    @Deprecated("Deprecated in Android, retained for runtime permissions")
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != requestPermissionsCode) return
        val audioGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (audioGranted) launchProjection() else {
            pendingCaptureResult?.error("PERMISSION_DENIED", "إذن Android المطلوب لم يُمنح.", null)
            pendingCaptureResult = null
        }
    }

    override fun onDestroy() { super.onDestroy(); activityScope.cancel() }
}
