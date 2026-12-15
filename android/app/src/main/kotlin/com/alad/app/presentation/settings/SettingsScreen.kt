package com.alad.app.presentation.settings

import android.content.Intent
import android.os.Build

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alad.app.R
import com.alad.app.data.repository.UserPreferencesRepository
import com.alad.app.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(viewModel: SettingsViewModel, onBack: () -> Unit = {}) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val apiKey by viewModel.userApiKey.collectAsState()
    val selectedMode by viewModel.dubbingMode.collectAsState()
    val selectedVoice by viewModel.voicePersona.collectAsState()
    val translationDelay by viewModel.translationDelay.collectAsState()
    val backgroundTransparency by viewModel.backgroundTransparency.collectAsState()
    val subtitleFontSize by viewModel.subtitleFontSize.collectAsState()
    val subtitleLines by viewModel.subtitleLines.collectAsState()
    val subtitleTextAlpha by viewModel.subtitleTextAlpha.collectAsState()
    val subtitleDisplayMode by viewModel.subtitleDisplayMode.collectAsState()
    val subtitleTextColor by viewModel.subtitleTextColor.collectAsState()
    val subtitleBackgroundColor by viewModel.subtitleBackgroundColor.collectAsState()
    val subtitleLineSpacing by viewModel.subtitleLineSpacing.collectAsState()
    val subtitleWordSpacing by viewModel.subtitleWordSpacing.collectAsState()
    val dubbingSpeed by viewModel.dubbingSpeed.collectAsState()
    val translationQualityMode by viewModel.translationQualityMode.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    var apiKeyVisible by remember { mutableStateOf(false) }

    AmbientBackground {
        Scaffold(
            topBar = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBack,
                        tint = Color.White
                    )

                    Spacer(modifier = Modifier.width(16.dp))

                    Text(
                        text = stringResource(R.string.settings),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    )
                }
            },
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            containerColor = Color.Transparent
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // 1. API Key Configuration
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    borderColor = NeonCyan,
                    borderAlpha = 0.25f
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(NeonCyan.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Key,
                                    contentDescription = null,
                                    tint = NeonCyan,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column {
                                Text(
                                    text = stringResource(R.string.gemini_api_key),
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    fontSize = 16.sp
                                )
                                Text(
                                    text = "Google AI Studio Live API",
                                    color = TextSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        OutlinedTextField(
                            value = apiKey,
                            onValueChange = viewModel::updateApiKey,
                            placeholder = { Text("AIzaSy...", color = TextSecondary.copy(alpha = 0.6f)) },
                            visualTransformation = if (apiKeyVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color(0x25FFFFFF),
                                unfocusedContainerColor = Color(0x12FFFFFF),
                                focusedBorderColor = NeonCyan,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.15f),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            trailingIcon = {
                                IconButton(onClick = { apiKeyVisible = !apiKeyVisible }) {
                                    Icon(
                                        imageVector = if (apiKeyVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = if (apiKeyVisible) stringResource(R.string.hide) else stringResource(R.string.show),
                                        tint = if (apiKeyVisible) NeonCyan else TextSecondary
                                    )
                                }
                            }
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = stringResource(R.string.api_key_guide),
                            color = TextSecondary,
                            fontSize = 13.sp,
                            lineHeight = 20.sp
                        )
                        Text(
                            text = "عند تشغيل الخدمة يُرسل صوت التشغيل المسموح بالتقاطه إلى Google Gemini للترجمة والدبلجة. لا نحفظ ملفاً صوتياً. صلاحية RECORD_AUDIO مطلوبة من Android لميزة التقاط صوت التشغيل، ولا نستخدم الميكروفون كمصدر للصوت.",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            lineHeight = 18.sp
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            NeonCyan.copy(alpha = 0.15f),
                                            NeonPurple.copy(alpha = 0.15f)
                                        )
                                    )
                                )
                                .border(
                                    BorderStroke(
                                        1.dp,
                                        Brush.horizontalGradient(
                                            listOf(
                                                NeonCyan.copy(alpha = 0.4f),
                                                NeonPurple.copy(alpha = 0.4f)
                                            )
                                        )
                                    ),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    uriHandler.openUri("https://aistudio.google.com/app/apikey")
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.get_api_key),
                                    color = NeonCyan,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )

                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = null,
                                    tint = NeonCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // User-selectable operating modes: subtitles, dubbing, or both.
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    borderColor = NeonCyan,
                    borderAlpha = 0.25f
                ) {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("وضع التشغيل", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf(
                                UserPreferencesRepository.MODE_SUBTITLE_ONLY to "ترجمة نصية",
                                UserPreferencesRepository.MODE_AUDIO_ONLY to "دبلجة صوتية",
                                UserPreferencesRepository.MODE_HYBRID to "الاثنان معاً"
                            ).forEach { (mode, label) ->
                                Box(
                                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                                        .background(if (selectedMode == mode) NeonCyan.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.06f))
                                        .border(1.dp, if (selectedMode == mode) NeonCyan else Color.White.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                                        .clickable { viewModel.updateDubbingMode(mode) }
                                        .padding(vertical = 12.dp, horizontal = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(label, color = Color.White, fontSize = 11.sp, fontWeight = if (selectedMode == mode) FontWeight.Bold else FontWeight.Normal)
                                }
                            }
                        }
                    }
                }

                // Gemini Live supports one selected voice per session (not separate voices per character).
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    borderColor = NeonCyan,
                    borderAlpha = 0.25f
                ) {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("صوت الدبلجة", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        var voiceExpanded by remember { mutableStateOf(false) }
                        ExposedDropdownMenuBox(
                            expanded = voiceExpanded,
                            onExpandedChange = { voiceExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = selectedVoice,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("الصوت المستخدم في الجلسة", color = TextSecondary) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = voiceExpanded) },
                                modifier = Modifier.menuAnchor().fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = NeonCyan,
                                    unfocusedBorderColor = Color.White.copy(alpha = 0.15f)
                                )
                            )
                            ExposedDropdownMenu(
                                expanded = voiceExpanded,
                                onDismissRequest = { voiceExpanded = false },
                                modifier = Modifier.background(Color(0xFF131D31))
                            ) {
                                UserPreferencesRepository.AVAILABLE_VOICES.forEach { voice ->
                                    DropdownMenuItem(
                                        text = { Text(voice, color = if (voice == selectedVoice) NeonCyan else Color.White) },
                                        onClick = {
                                            viewModel.updateVoicePersona(voice)
                                            voiceExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                        Text(
                            "تنبيه: Gemini Live يحدد صوتاً واحداً للجلسة؛ اختيار أصوات مستقلة لكل شخصية يحتاج نظاماً إضافياً غير موجود بعد.",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Subtitle appearance and latency controls
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    borderColor = NeonCyan,
                    borderAlpha = 0.25f
                ) {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("إعدادات الترجمة والنافذة", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        SettingSlider("تأخير عرض الترجمة: ${"%.2f".format(translationDelay / 1000f)} ثانية", translationDelay, 0f..5000f, 250f) { viewModel.updateTranslationDelay(it) }
                        SettingSlider("شفافية خلفية النافذة: ${backgroundTransparency.toInt()}%", backgroundTransparency, 0f..100f, 5f) { viewModel.updateBackgroundTransparency(it) }
                        SettingSlider("حجم خط الترجمة: ${subtitleFontSize.toInt()}", subtitleFontSize, 10f..32f, 1f) { viewModel.updateSubtitleFontSize(it) }
                        SettingSlider("عدد الأسطر الظاهرة: ${subtitleLines.toInt()}", subtitleLines, 1f..8f, 1f) { viewModel.updateSubtitleLines(it) }
                        SettingSlider("المسافة بين الأسطر: ${subtitleLineSpacing.toInt()}", subtitleLineSpacing, 0f..16f, 1f) { viewModel.updateSubtitleLineSpacing(it) }
                        SettingSlider("المسافة بين الكلمات: ${subtitleWordSpacing.toInt()}", subtitleWordSpacing, 0f..3f, 1f) { viewModel.updateSubtitleWordSpacing(it) }
                        SettingSlider("سرعة الدبلجة: ${"%.2f".format(dubbingSpeed)}×", dubbingSpeed, 0.75f..1.25f, 0.05f) { viewModel.updateDubbingSpeed(it) }
                        Text("موازنة سرعة الترجمة ودقتها", color = TextSecondary, fontSize = 13.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf("AUTO" to "تلقائي", "FAST" to "سريع", "ACCURATE" to "دقيق").forEach { (mode, label) ->
                                Box(
                                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                                        .background(if (translationQualityMode == mode) NeonCyan.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.06f))
                                        .border(1.dp, if (translationQualityMode == mode) NeonCyan else Color.White.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                                        .clickable { viewModel.updateTranslationQualityMode(mode) }
                                        .padding(vertical = 12.dp, horizontal = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) { Text(label, color = Color.White, fontSize = 11.sp) }
                            }
                        }
                        SettingSlider("شفافية نص الترجمة: ${(subtitleTextAlpha * 100).toInt()}%", subtitleTextAlpha * 100f, 0f..100f, 5f) { viewModel.updateSubtitleTextAlpha(it / 100f) }
                        Text("لون النص", color = TextSecondary, fontSize = 13.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            listOf(0xFFFFFFFF.toInt(), 0xFFFFD54F.toInt(), 0xFF80DEEA.toInt(), 0xFFFF8A80.toInt(), 0xFFB9F6CA.toInt()).forEach { colorValue ->
                                Box(
                                    modifier = Modifier.size(30.dp).clip(CircleShape)
                                        .background(Color(colorValue))
                                        .border(if (subtitleTextColor == colorValue) 3.dp else 1.dp, if (subtitleTextColor == colorValue) NeonCyan else Color.White.copy(alpha = 0.35f), CircleShape)
                                        .clickable { viewModel.updateSubtitleTextColor(colorValue) }
                                )
                            }
                        }
                        Text("لون خلفية المربع", color = TextSecondary, fontSize = 13.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            listOf(0xFF080D1A.toInt(), 0xFF000000.toInt(), 0xFF1B263B.toInt(), 0xFF263238.toInt(), 0xFF3E2723.toInt()).forEach { colorValue ->
                                Box(
                                    modifier = Modifier.size(30.dp).clip(CircleShape)
                                        .background(Color(colorValue))
                                        .border(if (subtitleBackgroundColor == colorValue) 3.dp else 1.dp, if (subtitleBackgroundColor == colorValue) NeonCyan else Color.White.copy(alpha = 0.35f), CircleShape)
                                        .clickable { viewModel.updateSubtitleBackgroundColor(colorValue) }
                                )
                            }
                        }
                        Text("وضع عرض النص", color = TextSecondary, fontSize = 13.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf("TRANSLATION" to "الترجمة فقط", "SOURCE" to "الأصلي فقط", "BOTH" to "كلاهما").forEach { (mode, label) ->
                                Box(
                                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                                        .background(if (subtitleDisplayMode == mode) NeonCyan.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.06f))
                                        .border(1.dp, if (subtitleDisplayMode == mode) NeonCyan else Color.White.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                                        .clickable { viewModel.updateSubtitleDisplayMode(mode) }
                                        .padding(vertical = 12.dp, horizontal = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) { Text(label, color = Color.White, fontSize = 11.sp, fontWeight = if (subtitleDisplayMode == mode) FontWeight.Bold else FontWeight.Normal) }
                            }
                        }
                    }
                }

                // Save Settings Button
                val interactionSource = remember { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()
                val scale by animateFloatAsState(
                    targetValue = if (isPressed) 0.98f else 1.0f,
                    label = "save_btn_scale"
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .scale(scale)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(NeonCyan, NeonBlue, NeonViolet)
                            )
                        )
                        .border(
                            BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                            shape = RoundedCornerShape(18.dp)
                        )
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = {
                                viewModel.saveSettings()
                                val savedMessage = context.getString(R.string.settings_saved)
                                scope.launch {
                                    try {
                                        snackbarHostState.showSnackbar(savedMessage)
                                    } catch (e: Exception) {
                                        android.util.Log.e("SettingsScreen", "Failed to display snackbar", e)
                                    }
                                }
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Save,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.save_settings),
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            fontSize = 16.sp
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        val versionName = try {
                            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "unknown"
                        } catch (_: Exception) { "unknown" }
                        val report = "FAYROOZ MOTARJEM error report\nVersion: $versionName\nAndroid: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})\nDevice: ${Build.MANUFACTURER} ${Build.MODEL}\nConnection: ${com.alad.app.data.repository.DubbingSessionRepository.connectionStatus.value}\n\nNo API key, audio, or subtitle text is included."
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "FAYROOZ MOTARJEM - Error Report")
                            putExtra(Intent.EXTRA_TEXT, report)
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "إرسال التقرير بموافقتك"))
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan)
                ) {
                    Text("مشاركة تقرير خطأ (اختياري وبموافقتك)")
                }

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}


@Composable
private fun SettingSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    step: Float,
    onValueChange: (Float) -> Unit
) {
    Column {
        Text(label, color = TextSecondary, fontSize = 12.sp)
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            steps = ((range.endInclusive - range.start) / step).toInt().coerceAtLeast(0) - 1
        )
    }
}
