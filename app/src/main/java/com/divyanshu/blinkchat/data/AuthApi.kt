package com.divyanshu.blinkchat.data

import com.divyanshu.blinkchat.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class AuthApi {
    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun login(username: String, password: String): AuthResult =
        authenticate("/login", username, password)

    suspend fun signup(username: String, password: String): AuthResult =
        authenticate("/signup", username, password)

    private suspend fun authenticate(
        path: String,
        username: String,
        password: String
    ): AuthResult = withContext(Dispatchers.IO) {
        try {
            val payload = JSONObject().apply {
                put("username", username)
                put("password", password)
            }.toString()

            val request = Request.Builder()
                .url("${BuildConfig.BASE_URL}$path")
                .post(payload.toRequestBody(jsonMediaType))
                .build()

            client.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                val json = try {
                    JSONObject(rawBody)
                } catch (_: Exception) {
                    null
                }

                if (json != null && json.optBoolean("success", false)) {
                    val token = json.optString("token", "")
                    val user = json.optString("username", username)
                    if (token.isNotEmpty()) {
                        AuthResult.Success(username = user, token = token)
                    } else {
                        AuthResult.Error("Server did not return an auth token.")
                    }
                } else {
                    val msg = json?.optString("message")?.takeIf { it.isNotBlank() }
                        ?: "Authentication failed (HTTP ${response.code})"
                    AuthResult.Error(msg)
                }
            }
        } catch (e: Exception) {
            AuthResult.Error(e.message ?: "Unable to reach server. Please try again.")
        }
    }
}
