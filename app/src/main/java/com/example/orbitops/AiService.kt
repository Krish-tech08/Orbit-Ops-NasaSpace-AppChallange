package com.example.orbitops

import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.delay
import org.json.JSONArray

class AiService {

    // Create a client with appropriate timeout for Groq (they're usually faster)
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    // --- GROQ API Configuration ---
    private val GROQ_API_URL = "https://api.groq.com/openai/v1/chat/completions"

    // Available Groq models (in order of preference)
    private val modelOptions = listOf(
        "llama-3.1-70b-versatile",
        "llama-3.1-8b-instant",
        "mixtral-8x7b-32768",
        "gemma2-9b-it"
    )


    private val GROQ_API_KEY = BuildConfig.GROQ_API_KEY

    suspend fun getAiResponse(query: String): String {
        if (GROQ_API_KEY == "YOUR_GROQ_API_KEY_HERE" || GROQ_API_KEY.isBlank()) {
            return "Configuration Error: Please get your Groq API key from https://console.groq.com/keys and add it to AiService.kt."
        }

        // Try each model until one works
        for (model in modelOptions) {
            val result = tryModel(model, query)
            if (!result.startsWith("Error:")) {
                return result
            }
        }

        return "Error: All Groq models failed. Please check your API key and internet connection."
    }

    private suspend fun tryModel(model: String, query: String): String {
        var currentDelay = 1000L
        val maxRetries = 2

        for (attempt in 1..maxRetries) {
            try {
                val jsonObject = JSONObject().apply {
                    put("model", model)
                    put("messages", JSONArray().apply {
                        // System message to define Stella's personality
                        put(JSONObject().apply {
                            put("role", "system")
                            put("content", "You are Stella, a futuristic space-themed AI assistant. You are knowledgeable about space, astronomy, and science. Respond in a friendly, engaging way with space-themed language and occasional emojis. Keep responses concise but informative.")
                        })
                        // User message
                        put(JSONObject().apply {
                            put("role", "user")
                            put("content", query)
                        })
                    })
                    put("temperature", 0.7)
                    put("max_tokens", 1000)
                    put("top_p", 0.9)
                    put("stream", false)
                }

                val body = jsonObject.toString()
                    .toRequestBody("application/json; charset=utf-8".toMediaType())

                val request = Request.Builder()
                    .url(GROQ_API_URL)
                    .post(body)
                    .addHeader("Authorization", "Bearer $GROQ_API_KEY")
                    .addHeader("Content-Type", "application/json")
                    .build()

                val response = client.newCall(request).execute()

                if (response.isSuccessful) {
                    val responseBody = response.body?.string()
                    return parseGroqResponse(responseBody)
                } else {
                    val errorBody = response.body?.string()
                    return "Error: HTTP ${response.code} with model $model\n$errorBody"
                }
            } catch (e: UnknownHostException) {
                return "Network Error: Cannot connect to Groq servers. Please check your internet connection."
            } catch (e: IOException) {
                if (attempt < maxRetries) {
                    delay(currentDelay)
                    currentDelay *= 2
                    continue
                }
                return "IO Error with model $model: ${e.message}"
            }
        }
        return "Error: Model $model failed after multiple retries."
    }

    private fun parseGroqResponse(responseBody: String?): String {
        return try {
            val json = JSONObject(responseBody)

            // Check for errors in the response
            if (json.has("error")) {
                val error = json.getJSONObject("error")
                return "API Error: ${error.getString("message")}"
            }

            val choices = json.getJSONArray("choices")

            if (choices.length() == 0) {
                return "Error: No response generated from the model."
            }

            val message = choices.getJSONObject(0).getJSONObject("message")
            val content = message.getString("content")

            // Return the cleaned response
            content.trim()

        } catch (e: Exception) {
            "Error parsing Groq response: ${e.message}\nOriginal Body: $responseBody"
        }
    }
}