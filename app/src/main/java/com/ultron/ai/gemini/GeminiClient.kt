package com.ultron.ai.gemini

import android.os.Handler
import android.os.Looper
import com.ultron.ai.security.SecureKeyStore
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException

sealed class GeminiResult {
    data class Success(val text: String) : GeminiResult()
    data class Failure(
        val message: String,
        val httpCode: Int? = null
    ) : GeminiResult()
}

class GeminiClient(
    private val secureKeyStore: SecureKeyStore
) {

    companion object {
        const val DEFAULT_MODEL = "gemini-3.5-flash-lite"

        private const val API_BASE =
            "https://generativelanguage.googleapis.com/v1beta/models/"

        private const val CONNECT_TIMEOUT = 15000
        private const val READ_TIMEOUT = 45000
    }

    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    fun generateResponse(
        prompt: String,
        model: String = DEFAULT_MODEL,
        callback: (GeminiResult) -> Unit
    ) {
        if (prompt.isBlank()) {
            callback(GeminiResult.Failure("Please enter a message."))
            return
        }

        if (!model.matches(Regex("[A-Za-z0-9._-]+"))) {
            callback(GeminiResult.Failure("Invalid Gemini model name."))
            return
        }

        val apiKey = secureKeyStore.getApiKey()

        if (apiKey.isNullOrBlank()) {
            callback(GeminiResult.Failure("Gemini API key is not saved."))
            return
        }

        try {
            executor.execute {
                val result = performRequest(prompt, model, apiKey)
                mainHandler.post {
                    callback(result)
                }
            }
        } catch (_: RejectedExecutionException) {
            callback(GeminiResult.Failure("Gemini service is unavailable."))
        }
    }

    private fun performRequest(
        prompt: String,
        model: String,
        apiKey: String
    ): GeminiResult {

        var connection: HttpURLConnection? = null

        return try {
            val url = URL("$API_BASE$model:generateContent")
            connection = url.openConnection() as HttpURLConnection

            connection.requestMethod = "POST"
            connection.connectTimeout = CONNECT_TIMEOUT
            connection.readTimeout = READ_TIMEOUT
            connection.doOutput = true

            connection.setRequestProperty(
                "Content-Type",
                "application/json; charset=UTF-8"
            )

            connection.setRequestProperty(
                "x-goog-api-key",
                apiKey
            )

            val parts = JSONArray().put(
                JSONObject().put("text", prompt)
            )

            val contents = JSONArray().put(
                JSONObject()
                    .put("role", "user")
                    .put("parts", parts)
            )

            val systemInstruction = JSONObject().put(
                "parts",
                JSONArray().put(
                    JSONObject().put(
                        "text",
                        "You are ULTRON AI, a helpful and polite " +
                            "mobile voice assistant. Reply naturally " +
                            "in the user's language. Use clear Hindi " +
                            "or Hinglish when appropriate. Keep spoken " +
                            "answers concise and easy to understand."
                    )
                )
            )

            val requestBody = JSONObject()
                .put("contents", contents)
                .put("systemInstruction", systemInstruction)
                .put(
                    "generationConfig",
                    JSONObject()
                        .put("temperature", 0.7)
                        .put("maxOutputTokens", 1024)
                )

            connection.outputStream.use { output ->
                output.write(
                    requestBody.toString().toByteArray(
                        StandardCharsets.UTF_8
                    )
                )
            }

            val statusCode = connection.responseCode

            val responseStream = if (statusCode in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream
            }

            val responseText = responseStream?.bufferedReader(
                StandardCharsets.UTF_8
            )?.use { it.readText() }.orEmpty()

            if (statusCode !in 200..299) {
                return GeminiResult.Failure(
                    getSafeErrorMessage(statusCode),
                    statusCode
                )
            }

            val responseJson = JSONObject(responseText)
            val candidates = responseJson.optJSONArray("candidates")

            if (candidates == null || candidates.length() == 0) {
                return GeminiResult.Failure(
                    "Gemini returned an empty response."
                )
            }

            val content = candidates
                .optJSONObject(0)
                ?.optJSONObject("content")

            val responseParts = content?.optJSONArray("parts")

            if (responseParts == null) {
                return GeminiResult.Failure(
                    "Gemini could not generate a text response."
                )
            }

            val answer = StringBuilder()

            for (index in 0 until responseParts.length()) {
                val part = responseParts.optJSONObject(index)
                val text = part?.optString("text").orEmpty()

                if (text.isNotBlank()) {
                    if (answer.isNotEmpty()) answer.append('\n')
                    answer.append(text)
                }
            }

            if (answer.isBlank()) {
                GeminiResult.Failure(
                    "Gemini returned no readable text."
                )
            } else {
                GeminiResult.Success(answer.toString().trim())
            }

        } catch (_: java.net.SocketTimeoutException) {
            GeminiResult.Failure("Gemini request timed out. Try again.")
        } catch (_: IOException) {
            GeminiResult.Failure("Network connection failed.")
        } catch (_: Exception) {
            GeminiResult.Failure("Gemini request failed unexpectedly.")
        } finally {
            connection?.disconnect()
        }
    }

    private fun getSafeErrorMessage(code: Int): String {
        return when (code) {
            400 -> "Invalid request or unsupported Gemini model."
            401 -> "Gemini API authentication failed. Check your API key."
            403 -> "Gemini API access denied. Check key restrictions."
            404 -> "Gemini model was not found. Check the model name."
            429 -> "Gemini usage limit reached. Try again later."
            500, 502, 503, 504 ->
                "Gemini service is temporarily unavailable."
            else -> "Gemini server returned an error."
        }
    }

    fun close() {
        executor.shutdownNow()
    }
}
