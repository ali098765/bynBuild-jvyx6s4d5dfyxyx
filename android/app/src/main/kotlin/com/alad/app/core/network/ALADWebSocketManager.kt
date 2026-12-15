package com.alad.app.core.network

import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.util.Log
import com.alad.app.core.text.DialectInstructions
import com.alad.app.core.text.QualityModeInstructions
import okhttp3.*
import okio.ByteString
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.atomic.AtomicLong

class ALADWebSocketManager(private val client: OkHttpClient) {
    private var webSocket: WebSocket? = null
    var onBinaryMessageReceived: ((ByteArray) -> Unit)? = null
    var onTextMessageReceived: ((String) -> Unit)? = null
    var onSourceTextReceived: ((String) -> Unit)? = null
    var onTurnComplete: (() -> Unit)? = null
    var onStatusChanged: ((String) -> Unit)? = null
    var onTrafficRateChanged: ((Long, Long) -> Unit)? = null

    companion object {
        private const val TAG = "ALADWebSocketManager"
        private const val GEMINI_WS_URL = "wss://generativelanguage.googleapis.com/ws/google.ai.generativelanguage.v1beta.GenerativeService.BidiGenerateContent"
    }

    private var isSetupComplete = false
    private var currentVoicePersona = "Kore"
    private var currentDubbingMode = "HYBRID"
    private var currentTargetDialect = ""
    private var currentApiKey = ""
    private var currentTargetLang = "ar"
    private var currentQualityMode = "AUTO"
    private var userRequestedDisconnect = false
    private var reconnectAttempt = 0
    private val reconnectHandler = Handler(Looper.getMainLooper())
    private var reconnectRunnable: Runnable? = null
    private val bytesSentInWindow = AtomicLong(0L)
    private val bytesReceivedInWindow = AtomicLong(0L)
    private val trafficRunnable = object : Runnable {
        override fun run() {
            onTrafficRateChanged?.invoke(bytesSentInWindow.getAndSet(0L), bytesReceivedInWindow.getAndSet(0L))
            if (!userRequestedDisconnect) reconnectHandler.postDelayed(this, 1000L)
        }
    }

    fun connect(
        apiKey: String,
        sourceLang: String,
        targetLang: String,
        voicePersona: String = "Kore",
        dubbingMode: String = "HYBRID",
        targetDialect: String = "",
        qualityMode: String = "AUTO"
    ) {
        currentVoicePersona = voicePersona.ifBlank { "Kore" }
        currentDubbingMode = dubbingMode
        currentTargetDialect = targetDialect
        currentApiKey = apiKey
        currentTargetLang = targetLang
        currentQualityMode = qualityMode.takeIf { it in setOf("AUTO", "FAST", "ACCURATE") } ?: "AUTO"
        userRequestedDisconnect = false
        reconnectAttempt = 0
        reconnectRunnable?.let { reconnectHandler.removeCallbacks(it) }
        reconnectHandler.removeCallbacks(trafficRunnable)
        bytesSentInWindow.set(0L)
        bytesReceivedInWindow.set(0L)
        reconnectHandler.postDelayed(trafficRunnable, 1000L)
        openConnection()
    }

    private fun openConnection() {
        if (userRequestedDisconnect || currentApiKey.isBlank()) return
        val finalUrl = "$GEMINI_WS_URL?key=$currentApiKey"
        val request = Request.Builder().url(finalUrl).build()
        isSetupComplete = false

        webSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                if (webSocket !== this@ALADWebSocketManager.webSocket) return
                Log.d(TAG, "Connected to Gemini Live API")
                onStatusChanged?.invoke("Connected")
                sendGeminiSetup(currentTargetLang, currentVoicePersona, currentDubbingMode, currentTargetDialect, currentQualityMode)
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                if (webSocket !== this@ALADWebSocketManager.webSocket) return
                bytesReceivedInWindow.addAndGet(text.toByteArray(Charsets.UTF_8).size.toLong())
                try {
                    val json = JSONObject(text)

                    if (json.has("serverContent") || json.has("server_content")) {
                        val serverContent = json.optJSONObject("serverContent") ?: json.optJSONObject("server_content")
                        if (serverContent != null) {
                            // 1. Output transcription: translated text for live subtitles
                            val outputTranscription = serverContent.optJSONObject("outputTranscription")
                                ?: serverContent.optJSONObject("output_transcription")
                            var receivedOutputTranscription = false
                            if (outputTranscription != null) {
                                val translatedText = outputTranscription.optString("text", "")
                                if (translatedText.isNotEmpty()) {
                                    receivedOutputTranscription = true
                                    Log.d(TAG, "Live subtitle update received (${translatedText.length} chars)")
                                    onTextMessageReceived?.invoke(translatedText)
                                }
                            }

                            // 2. Input transcription: source speech transcript
                            val inputTranscription = serverContent.optJSONObject("inputTranscription")
                                ?: serverContent.optJSONObject("input_transcription")
                            if (inputTranscription != null) {
                                val sourceText = inputTranscription.optString("text", "")
                                if (sourceText.isNotEmpty()) {
                                    Log.d(TAG, "Source transcript update received (${sourceText.length} chars)")
                                    onSourceTextReceived?.invoke(sourceText)
                                }
                            }

                            // 3. Model turn parts: audio PCM chunks & optional text parts
                            val modelTurn = serverContent.optJSONObject("modelTurn") ?: serverContent.optJSONObject("model_turn")
                            val parts = modelTurn?.optJSONArray("parts")
                            if (parts != null) {
                                for (i in 0 until parts.length()) {
                                    val part = parts.getJSONObject(i)

                                    if (part.has("text") && !receivedOutputTranscription) {
                                        val textDelta = part.optString("text", "")
                                        if (textDelta.isNotEmpty()) {
                                            Log.d(TAG, "Text part received (${textDelta.length} chars)")
                                            onTextMessageReceived?.invoke(textDelta)
                                        }
                                    }

                                    val inlineData = part.optJSONObject("inlineData") ?: part.optJSONObject("inline_data")
                                    if (inlineData != null) {
                                        val base64Data = inlineData.getString("data")
                                        val audioBytes = Base64.decode(base64Data, Base64.DEFAULT)
                                        onBinaryMessageReceived?.invoke(audioBytes)
                                    }
                                }
                            }

                            // 4. Check for turn completion
                            val turnComplete = serverContent.optBoolean("turnComplete", false)
                                || serverContent.optBoolean("turn_complete", false)
                            if (turnComplete) {
                                Log.d(TAG, "Turn complete from Gemini Live API")
                                onTurnComplete?.invoke()
                            }
                        }
                    } else if (json.has("setupComplete") || json.has("setup_complete")) {
                        isSetupComplete = true
                        reconnectAttempt = 0
                        Log.d(TAG, "Gemini Setup Complete - Ready for audio streaming")
                        onStatusChanged?.invoke("Gemini Ready")
                        // Do not replay audio captured before Gemini became ready;
                        // that audio is already stale relative to the playing video.
                    } else if (json.has("error")) {
                        val errMessage = json.getJSONObject("error").optString("message", "Unknown error")
                        Log.e(TAG, "API Error: $errMessage")
                        onStatusChanged?.invoke("Error: $errMessage")
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error parsing message", e)
                }
            }

            override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                if (webSocket !== this@ALADWebSocketManager.webSocket) return
                val text = bytes.utf8()
                onMessage(webSocket, text)
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                if (webSocket !== this@ALADWebSocketManager.webSocket) return
                isSetupComplete = false
                Log.d(TAG, "Closing: $code $reason")
                onStatusChanged?.invoke("Disconnected: $reason")
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                if (webSocket !== this@ALADWebSocketManager.webSocket) return
                isSetupComplete = false
                Log.e(TAG, "WebSocket error", t)
                onStatusChanged?.invoke("Error: ${t.message}")
                scheduleReconnect()
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                if (webSocket !== this@ALADWebSocketManager.webSocket) return
                isSetupComplete = false
                onStatusChanged?.invoke("Disconnected: $reason")
                scheduleReconnect()
            }
        })
    }

    private fun scheduleReconnect() {
        if (userRequestedDisconnect) return
        reconnectRunnable?.let { reconnectHandler.removeCallbacks(it) }
        val delaySeconds = (1L shl reconnectAttempt.coerceAtMost(5)).coerceAtMost(30L)
        reconnectAttempt = (reconnectAttempt + 1).coerceAtMost(6)
        onStatusChanged?.invoke("Reconnecting in ${delaySeconds}s")
        reconnectRunnable = Runnable {
            if (!userRequestedDisconnect) openConnection()
        }.also { reconnectHandler.postDelayed(it, delaySeconds * 1000L) }
    }

    private fun sendGeminiSetup(targetLang: String, voicePersona: String, dubbingMode: String, targetDialect: String, qualityMode: String) {
        val targetLangCode = targetLang.split("-")[0]

        val languageInstruction = if (targetLangCode == "ar") {
            val dialectInstruction = DialectInstructions.arabic(targetDialect)
            "Translate faithfully into Arabic. $dialectInstruction Preserve every meaning, profanity, humor, sarcasm, and idiom without sanitizing or inventing content."
        } else {
            "Translate faithfully into clear $targetLangCode. Preserve meaning, profanity, humor, sarcasm, and idioms without adding or omitting content."
        }

        val qualityInstruction = QualityModeInstructions.forMode(qualityMode)

        val setupPayload = JSONObject().apply {
            put("setup", JSONObject().apply {
                put("model", "models/gemini-3.8-live")
                put("generationConfig", JSONObject().apply {
                    put("responseModalities", JSONArray().put("AUDIO"))

                    put("speechConfig", JSONObject().apply {
                        put("voiceConfig", JSONObject().apply {
                            put("prebuiltVoiceConfig", JSONObject().apply {
                                put("voiceName", voicePersona.ifBlank { "Kore" })
                            })
                        })
                    })

                })

                put("systemInstruction", JSONObject().apply {
                    put("parts", JSONArray().put(JSONObject().apply {
                        put("text", "You are an expert real-time audiovisual dialogue translator and dubber. $languageInstruction $qualityInstruction Detect the spoken source language automatically and handle language switching within the same scene. Start translating as soon as a meaningful phrase is understood; do not wait for the sentence to finish. Do not summarize, shorten, censor, invent, or omit dialogue. Preserve speaker intent, names, relationships when known, emotion, whispering, shouting, laughter, and crying as far as the model can express them. Pace spoken output to fit the source utterance naturally without cutting words or rushing. Translate medical, scientific, and technical terminology precisely; when a term is unclear, do not fabricate a specific meaning. Speak using the configured voice $voicePersona. This session has one configured output voice; do not claim to create separate simultaneous identities for different characters. If speech is unclear, avoid guessing and wait for clearer context. If later context changes the transcript, provide corrected text without replaying already spoken audio when possible.")
                    }))
                })

                // Direct children of BidiGenerateContentSetup according to Google Gemini Live API specification
                put("inputAudioTranscription", JSONObject())
                put("outputAudioTranscription", JSONObject())
            })
        }
        Log.d(TAG, "Gemini Live configured voice: $voicePersona")
        webSocket?.send(setupPayload.toString())
    }

    fun sendAudioData(pcmData: ByteArray) {
        // Never queue pre-connection audio: replaying it creates obvious dubbing lag.
        if (!isSetupComplete) return
        sendAudioNow(Base64.encodeToString(pcmData, Base64.NO_WRAP))
    }

    private fun sendAudioNow(base64Audio: String) {
        val socket = webSocket ?: return
        // OkHttp buffers WebSocket sends internally. If that queue grows, discard
        // incoming stale capture frames until it drains instead of adding latency.
        if (socket.queueSize() > 64 * 1024L) return
        val inputPayload = JSONObject().apply {
            put("realtimeInput", JSONObject().apply {
                put("audio", JSONObject().apply {
                    put("mimeType", "audio/pcm;rate=16000")
                    put("data", base64Audio)
                })
            })
        }
        val payload = inputPayload.toString()
        if (socket.send(payload)) bytesSentInWindow.addAndGet(payload.toByteArray(Charsets.UTF_8).size.toLong())
    }

    fun disconnect() {
        userRequestedDisconnect = true
        isSetupComplete = false
        reconnectRunnable?.let { reconnectHandler.removeCallbacks(it) }
        reconnectRunnable = null
        reconnectHandler.removeCallbacks(trafficRunnable)
        onTrafficRateChanged?.invoke(0L, 0L)
        val oldSocket = webSocket
        webSocket = null
        oldSocket?.close(1000, "User requested stop")
        onStatusChanged?.invoke("Disconnected")
    }
}
