package com.aistudio.peelwall.rkvtzp.services

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

enum class AiProvider(
    val displayName: String,
    val defaultBaseUrl: String,
    val defaultModel: String,
    val keyHint: String
) {
    GROQ(
        displayName = "Groq",
        defaultBaseUrl = "https://api.groq.com/openai/v1/chat/completions",
        defaultModel = "llama-3.3-70b-versatile",
        keyHint = "gsk_..."
    ),
    GROK(
        displayName = "xAI Grok",
        defaultBaseUrl = "https://api.x.ai/v1/chat/completions",
        defaultModel = "grok-2-latest",
        keyHint = "xai-..."
    ),
    OPENAI(
        displayName = "ChatGPT (OpenAI)",
        defaultBaseUrl = "https://api.openai.com/v1/chat/completions",
        defaultModel = "gpt-4o-mini",
        keyHint = "sk-..."
    ),
    GEMINI(
        displayName = "Gemini (OpenAI API)",
        defaultBaseUrl = "https://generativelanguage.googleapis.com/v1beta/openai/chat/completions",
        defaultModel = "gemini-2.5-flash",
        keyHint = "AIza..."
    ),
    CUSTOM(
        displayName = "Custom OpenAI-Compat",
        defaultBaseUrl = "https://openrouter.ai/api/v1/chat/completions",
        defaultModel = "openai/gpt-4o-mini",
        keyHint = "Bearer key"
    );

    companion object {
        fun fromName(name: String): AiProvider = entries.firstOrNull { it.name == name } ?: GROQ
    }
}

data class AiConfig(
    val provider: AiProvider = AiProvider.GROQ,
    val apiKey: String = "",
    val customBaseUrl: String = "",
    val model: String = "",
    val userName: String = "",
    val userRole: String = "",
    val userInterests: String = "",
    val preferredTone: String = "Warm & energetic",
    val customPrompt: String = "Write a crisp 2-3 sentence Daily Resume briefing tailored to me with one actionable spark for today.",
    val scheduleEnabled: Boolean = false,
    val scheduleHour: Int = 8,
    val scheduleMinute: Int = 30,
    val lastResumeText: String = "",
    val lastResumeTimeMillis: Long = 0L
) {
    val resolvedEndpoint: String
        get() = customBaseUrl.trim().ifBlank { provider.defaultBaseUrl }

    val resolvedModel: String
        get() = model.trim().ifBlank { provider.defaultModel }
}

sealed class AiResumeResult {
    data class Success(val text: String) : AiResumeResult()
    data class Error(val message: String) : AiResumeResult()
}

/**
 * Multi-provider OpenAI-compatible HTTP client supporting Groq, xAI Grok, OpenAI ChatGPT,
 * Google Gemini's OpenAI compatibility endpoint, and any custom OpenAI-compatible base URL.
 */
object AiResumeClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .build()

    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

    suspend fun generateDailyResume(config: AiConfig): AiResumeResult = withContext(Dispatchers.IO) {
        val key = config.apiKey.trim()
        if (key.isEmpty()) {
            return@withContext AiResumeResult.Error("Add your ${config.provider.displayName} API key in Settings first.")
        }
        val endpoint = config.resolvedEndpoint
        if (!endpoint.startsWith("https://") && !endpoint.startsWith("http://")) {
            return@withContext AiResumeResult.Error("Enter a valid https:// endpoint URL.")
        }

        val profileBlock = buildString {
            if (config.userName.isNotBlank()) appendLine("Name: ${config.userName.trim()}")
            if (config.userRole.isNotBlank()) appendLine("Role / Focus: ${config.userRole.trim()}")
            if (config.userInterests.isNotBlank()) appendLine("Interests: ${config.userInterests.trim()}")
            if (config.preferredTone.isNotBlank()) appendLine("Tone: ${config.preferredTone.trim()}")
        }.ifBlank { "No profile details provided yet." }

        val systemPrompt =
            "You are writing a compact Daily Resume widget card for a personal Android widget wall. " +
                "Keep responses concise (under 65 words), uplifting, punchy, and free of markdown clutter."

        val userPrompt = buildString {
            appendLine("About me:")
            appendLine(profileBlock)
            appendLine()
            appendLine("Task:")
            appendLine(config.customPrompt.trim().ifBlank { "Give me a brief energizing Daily Resume for today." })
        }

        val bodyJson = JSONObject().apply {
            put("model", config.resolvedModel)
            put("temperature", 0.7)
            put("max_tokens", 180)
            put("messages", JSONArray().apply {
                put(JSONObject().put("role", "system").put("content", systemPrompt))
                put(JSONObject().put("role", "user").put("content", userPrompt))
            })
        }

        val request = Request.Builder()
            .url(endpoint)
            .addHeader("Authorization", "Bearer $key")
            .addHeader("Content-Type", "application/json")
            .post(bodyJson.toString().toRequestBody(JSON_MEDIA))
            .build()

        runCatching {
            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val detail = runCatching {
                        JSONObject(raw).optJSONObject("error")?.optString("message")
                    }.getOrNull().orEmpty()
                    return@withContext AiResumeResult.Error(
                        "HTTP ${response.code}: ${detail.ifBlank { "Request failed" }}"
                    )
                }
                val parsed = JSONObject(raw)
                    .optJSONArray("choices")
                    ?.optJSONObject(0)
                    ?.optJSONObject("message")
                    ?.optString("content")
                    ?.trim()
                    .orEmpty()
                if (parsed.isEmpty()) {
                    AiResumeResult.Error("Provider returned an empty response.")
                } else {
                    AiResumeResult.Success(parsed)
                }
            }
        }.getOrElse { ex ->
            AiResumeResult.Error(ex.localizedMessage ?: "Network error contacting AI provider.")
        }
    }
}
