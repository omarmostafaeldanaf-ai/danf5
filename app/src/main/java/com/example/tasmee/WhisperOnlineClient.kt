package com.example.tasmee

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

sealed class WhisperTranscribeResult {
    data class Success(val text: String, val providerLabel: String) : WhisperTranscribeResult()
    data object MissingApiKey : WhisperTranscribeResult()
    data class Error(val messageAr: String) : WhisperTranscribeResult()
}

private data class WhisperEndpointConfig(
    val url: String,
    val model: String,
    val providerLabel: String
)

/**
 * Online Whisper transcription client supporting Hugging Face Router API, Groq Whisper,
 * and OpenAI Whisper via a single WHISPER_API_KEY configured in AI Studio Secrets.
 */
class WhisperOnlineClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    fun hasConfiguredApiKey(): Boolean {
        val key = BuildConfig.WHISPER_API_KEY.trim()
        return key.isNotEmpty() && key != "MY_WHISPER_API_KEY"
    }

    fun activeProviderLabel(): String {
        val key = BuildConfig.WHISPER_API_KEY.trim()
        return resolveEndpoint(key).providerLabel
    }

    suspend fun transcribeWav(wavBytes: ByteArray): WhisperTranscribeResult = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.WHISPER_API_KEY.trim()
        if (apiKey.isEmpty() || apiKey == "MY_WHISPER_API_KEY") {
            return@withContext WhisperTranscribeResult.MissingApiKey
        }
        val config = resolveEndpoint(apiKey)

        val requestBody = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart(
                "file",
                "recitation.wav",
                wavBytes.toRequestBody("audio/wav".toMediaType())
            )
            .addFormDataPart("model", config.model)
            .addFormDataPart("language", "ar")
            .addFormDataPart("response_format", "json")
            .addFormDataPart("prompt", "تلاوة القرآن الكريم باللغة العربية الفصحى")
            .build()

        val request = Request.Builder()
            .url(config.url)
            .addHeader("Authorization", "Bearer $apiKey")
            .post(requestBody)
            .build()

        try {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val friendly = when (response.code) {
                        401, 403 -> "مفتاح Whisper غير صالح أو لا يملك الصلاحية المطلوبة."
                        429 -> "تم تجاوز حد الطلبات مؤقتاً، حاول بعد لحظات."
                        503 -> "خادم Whisper قيد التحميل الآن، حاول مرة أخرى."
                        else -> "تعذّر الاتصال بخادم Whisper (رمز ${response.code})."
                    }
                    return@withContext WhisperTranscribeResult.Error(friendly)
                }
                val text = parseTranscriptText(body)
                WhisperTranscribeResult.Success(
                    text = text,
                    providerLabel = config.providerLabel
                )
            }
        } catch (_: Throwable) {
            WhisperTranscribeResult.Error("تعذّر الاتصال بالإنترنت للوصول إلى Whisper.")
        }
    }

    private fun resolveEndpoint(apiKey: String): WhisperEndpointConfig = when {
        apiKey.startsWith("gsk_") -> WhisperEndpointConfig(
            url = "https://api.groq.com/openai/v1/audio/transcriptions",
            model = "whisper-large-v3-turbo",
            providerLabel = "Groq Whisper Large v3 Turbo"
        )
        apiKey.startsWith("sk-") -> WhisperEndpointConfig(
            url = "https://api.openai.com/v1/audio/transcriptions",
            model = "whisper-1",
            providerLabel = "OpenAI Whisper"
        )
        else -> WhisperEndpointConfig(
            url = "https://router.huggingface.co/v1/audio/transcriptions",
            model = "openai/whisper-large-v3-turbo",
            providerLabel = "Hugging Face Whisper Large v3 Turbo"
        )
    }

    private fun parseTranscriptText(rawJson: String): String {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) return ""
        return runCatching {
            JSONObject(trimmed).optString("text", "").trim()
        }.getOrDefault("")
    }
}
