package io.appfactory.loomtag.platform

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class PlatformComplexAdvisorClient : ComplexAdvisorRemoteClient {
    override val supportsByokRemote: Boolean = true

    override suspend fun askByokGemini(apiKey: String, prompt: String): Result<String> {
        if (apiKey.isBlank()) {
            return Result.failure(IllegalArgumentException("Gemini API key is required."))
        }
        return withContext(Dispatchers.IO) {
            executeGeminiRequest(apiKey.trim(), prompt)
        }
    }

    private fun executeGeminiRequest(apiKey: String, prompt: String): Result<String> {
        var connection: HttpURLConnection? = null
        return try {
            connection =
                (URL(GEMINI_ENDPOINT).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = TIMEOUT_MS
                    readTimeout = TIMEOUT_MS
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    setRequestProperty("x-goog-api-key", apiKey)
                }
            val payload = buildRequestPayload(prompt)
            connection.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
            parseGeminiResponse(connection)
        } catch (e: IOException) {
            Log.w(TAG, "Gemini network request failed", e)
            Result.failure(e)
        } catch (e: JSONException) {
            Log.w(TAG, "Gemini JSON parsing failed", e)
            Result.failure(e)
        } catch (e: SecurityException) {
            Log.w(TAG, "Network permission unavailable", e)
            Result.failure(e)
        } finally {
            connection?.disconnect()
        }
    }

    private fun buildRequestPayload(prompt: String): String {
        val part = JSONObject().put("text", prompt)
        val content = JSONObject().put("parts", JSONArray().put(part))
        return JSONObject().put("contents", JSONArray().put(content)).toString()
    }

    private fun parseGeminiResponse(connection: HttpURLConnection): Result<String> {
        val code = connection.responseCode
        val stream = if (code in 200..299) connection.inputStream else connection.errorStream
        val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
        if (code !in 200..299) {
            return Result.failure(IllegalStateException("Gemini HTTP $code: $body"))
        }
        val root = JSONObject(body)
        val text =
            root.optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
                ?.optJSONObject(0)
                ?.optString("text")
                .orEmpty()
                .trim()
        return if (text.isNotEmpty()) {
            Result.success(text)
        } else {
            Result.failure(IllegalStateException("Empty Gemini response"))
        }
    }

    private companion object {
        const val TAG = "PlatformComplexAdvisor"
        const val TIMEOUT_MS = 15_000
        const val GEMINI_ENDPOINT =
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent"
    }
}
