package com.example.mobile_computing_project.agent

import android.util.Log
import com.example.mobile_computing_project.BuildConfig
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

sealed class GeminiResult {
    data class Success(val reply: String) : GeminiResult()
    data class Error(val message: String, val code: Int? = null) : GeminiResult()
}

class GeminiAgentClient(
    private val apiKey: String = BuildConfig.GEMINI_API_KEY,
    private val model: String = DEFAULT_MODEL,
    private val client: OkHttpClient = defaultClient()
) {

    fun getResponse(
        prompt: String,
        systemPrompt: String,
        chatHistory: JSONArray = JSONArray(),
        callback: (GeminiResult) -> Unit
    ): Call? {
        if (apiKey.isBlank()) {
            callback(GeminiResult.Error("Gemini API key is missing. Add GEMINI_API_KEY in local.properties."))
            return null
        }

        // Build messages array: system prompt + previous chat history + current user message
        val messages = JSONArray()
        messages.put(
            JSONObject()
                .put("role", "system")
                .put("content", systemPrompt)
        )

        for (i in 0 until chatHistory.length()) {
            messages.put(chatHistory.getJSONObject(i))
        }

        messages.put(
            JSONObject()
                .put("role", "user")
                .put("content", prompt)
        )

        val requestBody = JSONObject().apply {
            put("model", model)
            put("messages", messages)
        }

        val request = Request.Builder()
            .url(API_URL)
            .addHeader("Authorization", "Bearer $apiKey")
            .post(
                requestBody.toString()
                    .toRequestBody("application/json".toMediaTypeOrNull())
            )
            .build()

        val call = client.newCall(request)
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                Log.e(TAG, "API Failed", e)
                callback(GeminiResult.Error("Network error: ${e.message ?: "Unable to reach Gemini"}"))
            }

            override fun onResponse(call: Call, response: Response) {
                response.use { res ->
                    val body = res.body?.string()
                    Log.v(TAG, body ?: "empty")

                    if (!res.isSuccessful || body.isNullOrBlank()) {
                        val apiError = extractErrorMessage(body)
                            ?: "API error (${res.code}): ${res.message}"
                        callback(GeminiResult.Error(apiError, code = res.code))
                        return
                    }

                    try {
                        val jsonObject = JSONObject(body)
                        val jsonArray = jsonObject.getJSONArray("choices")
                        val textResult = jsonArray.getJSONObject(0)
                            .getJSONObject("message")
                            .getString("content")
                            .trim()
                        callback(GeminiResult.Success(textResult))
                    } catch (e: Exception) {
                        Log.e(TAG, "Failed to parse Gemini response", e)
                        callback(GeminiResult.Error("Failed to parse response: ${e.message}"))
                    }
                }
            }
        })
        return call
    }

    suspend fun sendMessage(
        prompt: String,
        systemPrompt: String,
        chatHistory: JSONArray = JSONArray()
    ): GeminiResult = suspendCancellableCoroutine { continuation ->
        val call = getResponse(prompt, systemPrompt, chatHistory) { result ->
            if (continuation.isActive) {
                continuation.resume(result)
            }
        }
        continuation.invokeOnCancellation {
            call?.cancel()
        }
    }

    private fun extractErrorMessage(body: String?): String? {
        if (body.isNullOrBlank()) return null
        return try {
            val root = JSONObject(body)
            when {
                root.has("error") -> {
                    val err = root.optJSONObject("error")
                    err?.optString("message")?.takeIf { it.isNotBlank() }
                        ?: root.optString("error").takeIf { it.isNotBlank() }
                }
                else -> null
            }
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        private const val TAG = "Gemini"
        const val API_URL = "https://generativelanguage.googleapis.com/v1beta/openai/chat/completions"
        const val DEFAULT_MODEL = "gemini-3.5-flash-lite"

        private fun defaultClient(): OkHttpClient {
            return OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .build()
        }
    }
}
