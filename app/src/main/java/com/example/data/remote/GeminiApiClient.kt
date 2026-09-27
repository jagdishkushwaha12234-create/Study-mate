package com.example.data.remote

import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

object GeminiApiClient {
    private const val TAG = "GeminiApiClient"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/"

    // Modern supported models strictly matching AI Studio skill guidelines
    const val MODEL_PRO_REASONING = "gemini-3.1-pro-preview"
    const val MODEL_FLASH_GENERAL = "gemini-3.5-flash"
    const val MODEL_FLASH_LITE = "gemini-3.1-flash-lite-preview"
    const val MODEL_IMAGE_GEN = "gemini-3.1-flash-image-preview"

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private fun getApiKey(): String {
        return try {
            BuildConfig.GEMINI_API_KEY
        } catch (e: Exception) {
            ""
        }
    }

    /**
     * Generate content with Gemini API.
     * Supports high thinking mode (ThinkingLevel.HIGH) on gemini-3.1-pro-preview,
     * system instructions, and multi-turn conversations.
     */
    suspend fun generateContent(
        prompt: String,
        model: String = MODEL_FLASH_GENERAL,
        systemInstruction: String? = null,
        enableHighThinking: Boolean = false,
        conversationHistory: List<Pair<String, String>> = emptyList(), // role ("user"/"model") to text
        imageBitmap: Bitmap? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        val apiKey = getApiKey()
        if (apiKey.isBlank() || apiKey == "MY_GEMINI_API_KEY") {
            Log.w(TAG, "GEMINI_API_KEY is not set or placeholder.")
        }

        try {
            val url = "$BASE_URL$model:generateContent?key=$apiKey"
            val jsonRoot = JSONObject()

            // Contents array
            val contentsArray = JSONArray()

            // Previous conversation history turns
            for (turn in conversationHistory) {
                val turnObj = JSONObject()
                turnObj.put("role", if (turn.first == "user") "user" else "model")
                val partsArray = JSONArray()
                val partObj = JSONObject()
                partObj.put("text", turn.second)
                partsArray.put(partObj)
                turnObj.put("parts", partsArray)
                contentsArray.put(turnObj)
            }

            // Current turn
            val currentTurn = JSONObject()
            currentTurn.put("role", "user")
            val currentParts = JSONArray()

            // If image is provided, add inlineData
            if (imageBitmap != null) {
                val imagePart = JSONObject()
                val inlineData = JSONObject()
                inlineData.put("mimeType", "image/jpeg")
                inlineData.put("data", bitmapToBase64(imageBitmap))
                imagePart.put("inlineData", inlineData)
                currentParts.put(imagePart)
            }

            val textPart = JSONObject()
            textPart.put("text", prompt)
            currentParts.put(textPart)
            currentTurn.put("parts", currentParts)
            contentsArray.put(currentTurn)

            jsonRoot.put("contents", contentsArray)

            // System Instruction
            if (!systemInstruction.isNullOrBlank()) {
                val sysInstObj = JSONObject()
                val sysParts = JSONArray()
                val sysPart = JSONObject()
                sysPart.put("text", systemInstruction)
                sysParts.put(sysPart)
                sysInstObj.put("parts", sysParts)
                jsonRoot.put("systemInstruction", sysInstObj)
            }

            // Generation Config
            val genConfig = JSONObject()
            if (enableHighThinking && model == MODEL_PRO_REASONING) {
                // High thinking mode mandate: gemini-3.1-pro-preview with thinkingLevel HIGH. Do not set maxOutputTokens.
                val thinkingConfig = JSONObject()
                thinkingConfig.put("thinkingLevel", "HIGH")
                genConfig.put("thinkingConfig", thinkingConfig)
            } else {
                genConfig.put("temperature", 0.7)
            }

            jsonRoot.put("generationConfig", genConfig)

            val body = jsonRoot.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
            val request = Request.Builder()
                .url(url)
                .post(body)
                .build()

            val response = client.newCall(request).execute()
            val responseBody = response.body?.string().orEmpty()

            if (!response.isSuccessful) {
                Log.e(TAG, "Gemini API error ($model): ${response.code} $responseBody")
                return@withContext Result.failure(Exception("API returned ${response.code}: $responseBody"))
            }

            val parsedJson = JSONObject(responseBody)
            val candidates = parsedJson.optJSONArray("candidates")
            if (candidates != null && candidates.length() > 0) {
                val firstCandidate = candidates.getJSONObject(0)
                val content = firstCandidate.optJSONObject("content")
                val parts = content?.optJSONArray("parts")
                if (parts != null && parts.length() > 0) {
                    val fullText = StringBuilder()
                    for (i in 0 until parts.length()) {
                        val part = parts.getJSONObject(i)
                        if (part.has("text")) {
                            fullText.append(part.getString("text"))
                        }
                    }
                    return@withContext Result.success(fullText.toString())
                }
            }

            Result.failure(Exception("No candidate content received from model"))
        } catch (e: Exception) {
            Log.e(TAG, "Failed calling Gemini API", e)
            Result.failure(e)
        }
    }

    private fun bitmapToBase64(bitmap: Bitmap): String {
        val outputStream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 80, outputStream)
        return Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)
    }
}
